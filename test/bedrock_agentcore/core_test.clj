(ns bedrock-agentcore.core-test
  (:require [clojure.test :refer :all]
            [ring.mock.request :as mock]
            [cheshire.core :as json]
            [bedrock-agentcore.core :as core]))

(deftest test-create-app
  (testing "create-app returns a BedrockAgentCoreApp record"
    (let [app (core/create-app)]
      (is (instance? bedrock_agentcore.core.BedrockAgentCoreApp app))
      (is (nil? (:entrypoint-fn app)))
      (is (empty? (:middleware app)))
      (is (empty? (:routes app))))))

(deftest test-entrypoint
  (testing "entrypoint sets the handler function"
    (let [app (core/create-app)
          handler-fn (fn [x] x)
          app-with-entrypoint (core/entrypoint app handler-fn)]
      (is (= handler-fn (:entrypoint-fn app-with-entrypoint))))))

(deftest test-add-middleware
  (testing "add-middleware appends middleware to the app"
    (let [app (core/create-app)
          middleware-fn1 (fn [handler] handler)
          middleware-fn2 (fn [handler] handler)
          app-with-middleware (-> app
                                  (core/add-middleware middleware-fn1)
                                  (core/add-middleware middleware-fn2))]
      (is (= [middleware-fn1 middleware-fn2] (:middleware app-with-middleware))))))

(deftest test-request-context-creation
  (testing "create-request-context extracts correct headers"
    (let [request {:headers {"x-request-id" "test-req-123"
                           "x-session-id" "test-session-456"
                           "x-access-token" "test-token"
                           "authorization" "Bearer xyz"
                           "x-custom-header1" "value1"
                           "x-custom-header2" "value2"
                           "other-header" "ignored"}}
          context (#'bedrock-agentcore.core/create-request-context request)]
      (is (= "test-req-123" (:request-id context)))
      (is (= "test-session-456" (:session-id context)))
      (is (= "test-token" (:access-token context)))
      (is (= "Bearer xyz" (:authorization context)))
      (is (= {"x-custom-header1" "value1" "x-custom-header2" "value2"} 
             (:custom-headers context)))))
  
  (testing "create-request-context generates UUID when no request-id"
    (let [request {:headers {}}
          context (#'bedrock-agentcore.core/create-request-context request)]
      (is (string? (:request-id context)))
      (is (> (count (:request-id context)) 0)))))

(deftest test-ping-handler
  (testing "ping endpoint returns healthy status"
    (let [request (mock/request :get "/ping")
          response (#'bedrock-agentcore.core/ping-handler request)]
      (is (= 200 (:status response)))
      (is (= "application/json" (get-in response [:headers "Content-Type"])))
      (let [body (json/parse-string (:body response) true)]
        (is (= "healthy" (:status body)))))))

(deftest test-entrypoint-handler
  (testing "entrypoint-handler processes requests successfully"
    (let [test-handler (fn [body] {:message "success" :data body})
          handler-fn (#'bedrock-agentcore.core/entrypoint-handler test-handler)
          request {:headers {"x-session-id" "test-session"}
                   :body {:test "data"}}
          response (handler-fn request)]
      (is (= 200 (:status response)))
      (is (= "application/json" (get-in response [:headers "Content-Type"])))
      (let [body (json/parse-string (:body response) true)]
        (is (= "success" (:message body)))
        (is (= {:test "data"} (:data body))))))
  
  (testing "entrypoint-handler handles exceptions"
    (let [failing-handler (fn [_] (throw (Exception. "Test error")))
          handler-fn (#'bedrock-agentcore.core/entrypoint-handler failing-handler)
          request {:headers {} :body {}}
          response (handler-fn request)]
      (is (= 500 (:status response)))
      (is (= "application/json" (get-in response [:headers "Content-Type"])))
      (let [body (json/parse-string (:body response) true)]
        (is (= "Internal server error" (:error body)))))))

(deftest test-middleware-application
  (testing "apply-middleware applies middleware in correct order"
    (let [middleware1 (fn [handler] 
                        (fn [request] 
                          (let [response (handler request)]
                            (assoc response :middleware1 true))))
          middleware2 (fn [handler]
                        (fn [request]
                          (let [response (handler request)]
                            (assoc response :middleware2 true))))
          base-handler (fn [request] {:status 200 :base true})
          final-handler (#'bedrock-agentcore.core/apply-middleware 
                         base-handler [middleware1 middleware2])
          response (final-handler {})]
      (is (:base response))
      (is (:middleware1 response))
      (is (:middleware2 response)))))

(deftest test-get-request-context
  (testing "get-request-context returns current context"
    (let [test-context {:request-id "test-123" :session-id "session-456"}]
      (binding [core/*request-context* test-context]
        (is (= test-context (core/get-request-context))))))
  
  (testing "get-request-context returns nil when no context"
    (is (nil? (core/get-request-context)))))

(deftest test-create-handler
  (testing "create-handler creates a proper Ring handler"
    (let [test-entrypoint (fn [body] {:response "test"})
          app (-> (core/create-app)
                  (core/entrypoint test-entrypoint))
          handler (core/create-handler app)]
      (is (fn? handler))))
  
  (testing "handler responds to ping endpoint"
    (let [app (core/create-app)
          handler (core/create-handler app)
          request (mock/request :get "/ping")
          response (handler request)]
      (is (= 200 (:status response)))))
  
  (testing "handler responds to POST / with entrypoint"
    (let [test-entrypoint (fn [body] {:response "handled"})
          app (-> (core/create-app)
                  (core/entrypoint test-entrypoint))
          handler (core/create-handler app)
          request (-> (mock/request :post "/")
                      (mock/json-body {:test "data"}))
          response (handler request)]
      (is (= 200 (:status response)))))
  
  (testing "handler returns 404 for unknown routes"
    (let [app (core/create-app)
          handler (core/create-handler app)
          request (mock/request :get "/unknown")
          response (handler request)]
      (is (= 404 (:status response))))))

(deftest test-run-app
  (testing "run-app accepts options"
    ;; We can't easily test the actual server startup in unit tests
    ;; but we can test that the function accepts the expected parameters
    (let [app (-> (core/create-app)
                  (core/entrypoint (fn [x] x)))]
      ;; This would start a server, so we just test the function exists
      ;; and accepts the expected signature
      (is (fn? core/run-app))
      ;; Test with no options
      (is (thrown? Exception (core/run-app app)))
      ;; Test with options (would throw because no proper handler setup for testing)
      (is (thrown? Exception (core/run-app app {:port 8081}))))))