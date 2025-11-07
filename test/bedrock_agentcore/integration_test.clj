(ns bedrock-agentcore.integration-test
  (:require [clojure.test :refer :all]
            [ring.mock.request :as mock]
            [cheshire.core :as json]
            [bedrock-agentcore.core :as core]
            [bedrock-agentcore.memory :as memory]
            [bedrock-agentcore.tools :as tools]))

(deftest test-full-app-integration
  (testing "Complete app with entrypoint, memory, and tools"
    (let [memory-client (memory/create-memory-client)
          code-tool (tools/create-code-interpreter "integration-session")
          browser-tool (tools/create-browser "integration-session")
          tools-map {:code code-tool :browser browser-tool}
          
          ;; Agent handler that uses both memory and tools
          agent-handler (fn [request]
                          (let [context (core/get-request-context)
                                has-memory (some? (:memories request))
                                has-tools (some? (:tools request))]
                            {:response "Integration test successful"
                             :session-id (:session-id context)
                             :has-memory has-memory
                             :has-tools has-tools
                             :tool-count (count (:tools request))
                             :request-data request}))
          
          ;; Create app with all middleware
          app (-> (core/create-app)
                  (core/entrypoint agent-handler)
                  (core/add-middleware (memory/with-memory memory-client "integration-test"))
                  (core/add-middleware (tools/with-tools tools-map)))
          
          ;; Create handler and test
          handler (core/create-handler app)
          request (-> (mock/request :post "/")
                      (mock/json-body {:test "integration"})
                      (mock/header "x-session-id" "integration-session-123"))
          response (handler request)]
      
      (is (= 200 (:status response)))
      (let [body (json/parse-string (:body response) true)]
        (is (= "Integration test successful" (:response body)))
        (is (= "integration-session-123" (:session-id body)))
        (is (true? (:has-memory body)))
        (is (true? (:has-tools body)))
        (is (= 2 (:tool-count body)))))))

(deftest test-memory-middleware-integration
  (testing "Memory middleware integrates correctly with core app"
    (let [memory-client (memory/create-memory-client)
          test-handler (fn [request]
                         {:memories-included (some? (:memories request))
                          :context-available (some? (core/get-request-context))})
          app (-> (core/create-app)
                  (core/entrypoint test-handler)
                  (core/add-middleware (memory/with-memory memory-client "test-ns")))
          handler (core/create-handler app)
          request (-> (mock/request :post "/")
                      (mock/json-body {:test "memory"})
                      (mock/header "x-session-id" "memory-session"))
          response (handler request)]
      
      (is (= 200 (:status response)))
      (let [body (json/parse-string (:body response) true)]
        (is (true? (:memories-included body)))
        (is (true? (:context-available body))))))

(deftest test-tools-middleware-integration
  (testing "Tools middleware integrates correctly with core app"
    (let [code-tool (tools/create-code-interpreter "tools-session")
          browser-tool (tools/create-browser "tools-session")
          tools-map {:code code-tool :browser browser-tool}
          test-handler (fn [request]
                         {:tools-included (some? (:tools request))
                          :tool-types (keys (:tools request))
                          :context-available (some? (core/get-request-context))})
          app (-> (core/create-app)
                  (core/entrypoint test-handler)
                  (core/add-middleware (tools/with-tools tools-map)))
          handler (core/create-handler app)
          request (-> (mock/request :post "/")
                      (mock/json-body {:test "tools"}))
          response (handler request)]
      
      (is (= 200 (:status response)))
      (let [body (json/parse-string (:body response) true)]
        (is (true? (:tools-included body)))
        (is (= [:code :browser] (sort (:tool-types body))))
        (is (true? (:context-available body))))))

(deftest test-middleware-order
  (testing "Multiple middleware applied in correct order"
    (let [memory-client (memory/create-memory-client)
          tools-map {:test-tool (tools/create-code-interpreter "order-session")}
          middleware-order (atom [])
          
          tracking-middleware1 (fn [handler]
                                 (fn [request]
                                   (swap! middleware-order conj :middleware1)
                                   (handler request)))
          tracking-middleware2 (fn [handler]
                                 (fn [request]
                                   (swap! middleware-order conj :middleware2)
                                   (handler request)))
          
          test-handler (fn [request] {:order @middleware-order})
          
          app (-> (core/create-app)
                  (core/entrypoint test-handler)
                  (core/add-middleware tracking-middleware1)
                  (core/add-middleware tracking-middleware2)
                  (core/add-middleware (memory/with-memory memory-client "order-test"))
                  (core/add-middleware (tools/with-tools tools-map)))
          
          handler (core/create-handler app)
          request (-> (mock/request :post "/")
                      (mock/json-body {}))
          response (handler request)]
      
      (is (= 200 (:status response)))
      ;; Middleware is applied in reverse order (last added, first executed)
      (let [body (json/parse-string (:body response) true)
            order (:order body)]
        (is (= [:middleware2 :middleware1] order)))))

(deftest test-error-handling-integration
  (testing "Error handling works across integrated components"
    (let [memory-client (memory/create-memory-client)
          failing-handler (fn [_] (throw (Exception. "Integration test error")))
          app (-> (core/create-app)
                  (core/entrypoint failing-handler)
                  (core/add-middleware (memory/with-memory memory-client "error-test")))
          handler (core/create-handler app)
          request (-> (mock/request :post "/")
                      (mock/json-body {}))
          response (handler request)]
      
      (is (= 500 (:status response)))
      (let [body (json/parse-string (:body response) true)]
        (is (= "Internal server error" (:error body))))))

(deftest test-request-context-flow
  (testing "Request context flows through all components"
    (let [memory-client (memory/create-memory-client)
          context-capturing-handler (fn [request]
                                      (let [context (core/get-request-context)]
                                        {:context context
                                         :request-has-memories (some? (:memories request))}))
          app (-> (core/create-app)
                  (core/entrypoint context-capturing-handler)
                  (core/add-middleware (memory/with-memory memory-client "context-test")))
          handler (core/create-handler app)
          request (-> (mock/request :post "/")
                      (mock/json-body {:test "context"})
                      (mock/header "x-session-id" "context-session")
                      (mock/header "x-request-id" "context-request")
                      (mock/header "x-custom-header" "custom-value"))
          response (handler request)]
      
      (is (= 200 (:status response)))
      (let [body (json/parse-string (:body response) true)
            context (:context body)]
        (is (= "context-session" (:session-id context)))
        (is (= "context-request" (:request-id context)))
        (is (= {"x-custom-header" "custom-value"} (:custom-headers context)))
        (is (true? (:request-has-memories body))))))

(deftest test-real-world-agent-simulation
  (testing "Simulate a realistic agent with memory and tools"
    (let [memory-client (memory/create-memory-client)
          code-tool (tools/create-code-interpreter "agent-session")
          browser-tool (tools/create-browser "agent-session")
          tools-map {:code code-tool :browser browser-tool}
          
          ;; Realistic agent that processes requests and uses tools
          agent-handler (fn [request]
                          (let [context (core/get-request-context)
                                session-id (:session-id context)
                                user-input (:prompt request)
                                available-tools (keys (:tools request))]
                            
                            ;; Simulate agent decision making
                            (cond
                              (and user-input (.contains user-input "code"))
                              (let [code-result (tools/execute (:code (:tools request)) 
                                                               {:code "print('Hello from agent')"})]
                                {:response "I executed your code request"
                                 :action "code-execution"
                                 :result code-result
                                 :session-id session-id})
                              
                              (and user-input (.contains user-input "browse"))
                              (let [browser-result (tools/execute (:browser (:tools request))
                                                                  {:url "https://example.com"})]
                                {:response "I browsed the web for you"
                                 :action "web-browsing"
                                 :result browser-result
                                 :session-id session-id})
                              
                              :else
                              {:response "I'm ready to help with code execution or web browsing"
                               :available-tools available-tools
                               :session-id session-id})))
          
          app (-> (core/create-app)
                  (core/entrypoint agent-handler)
                  (core/add-middleware (memory/with-memory memory-client "realistic-agent"))
                  (core/add-middleware (tools/with-tools tools-map)))
          
          handler (core/create-handler app)]
      
      ;; Test general request
      (let [general-request (-> (mock/request :post "/")
                                (mock/json-body {:prompt "Hello agent"})
                                (mock/header "x-session-id" "realistic-session"))
            general-response (handler general-request)
            general-body (json/parse-string (:body general-response) true)]
        (is (= 200 (:status general-response)))
        (is (.contains (:response general-body) "ready to help"))
        (is (= [:browser :code] (sort (:available-tools general-body)))))
      
      ;; Test code execution request
      (let [code-request (-> (mock/request :post "/")
                             (mock/json-body {:prompt "Please run some code for me"})
                             (mock/header "x-session-id" "realistic-session"))
            code-response (handler code-request)
            code-body (json/parse-string (:body code-response) true)]
        (is (= 200 (:status code-response)))
        (is (= "code-execution" (:action code-body)))
        (is (true? (get-in code-body [:result :success]))))
      
      ;; Test browsing request
      (let [browse-request (-> (mock/request :post "/")
                               (mock/json-body {:prompt "Can you browse the web?"})
                               (mock/header "x-session-id" "realistic-session"))
            browse-response (handler browse-request)
            browse-body (json/parse-string (:body browse-response) true)]
        (is (= 200 (:status browse-response)))
        (is (= "web-browsing" (:action browse-body)))
        (is (true? (get-in browse-body [:result :success]))))))

(deftest test-health-endpoint-integration
  (testing "Health endpoint works with middleware stack"
    (let [memory-client (memory/create-memory-client)
          tools-map {:test-tool (tools/create-code-interpreter "health-session")}
          test-handler (fn [_] {:response "should not be called"})
          app (-> (core/create-app)
                  (core/entrypoint test-handler)
                  (core/add-middleware (memory/with-memory memory-client "health-test"))
                  (core/add-middleware (tools/with-tools tools-map)))
          handler (core/create-handler app)
          request (mock/request :get "/ping")
          response (handler request)]
      
      (is (= 200 (:status response)))
      (let [body (json/parse-string (:body response) true)]
        (is (= "healthy" (:status body)))))))