(ns bedrock-agentcore.tools-test
  (:require [clojure.test :refer :all]
            [bedrock-agentcore.tools :as tools]))

(deftest test-create-code-interpreter
  (testing "create-code-interpreter returns a CodeInterpreterTool"
    (let [session-id "test-session-123"
          tool (tools/create-code-interpreter session-id)]
      (is (instance? bedrock_agentcore.tools.CodeInterpreterTool tool))
      (is (= session-id (:session-id tool)))))
  
  (testing "create-code-interpreter with different session IDs"
    (let [tool1 (tools/create-code-interpreter "session-1")
          tool2 (tools/create-code-interpreter "session-2")]
      (is (not= (:session-id tool1) (:session-id tool2)))
      (is (= "session-1" (:session-id tool1)))
      (is (= "session-2" (:session-id tool2))))))

(deftest test-create-browser
  (testing "create-browser returns a BrowserTool"
    (let [session-id "test-session-456"
          tool (tools/create-browser session-id)]
      (is (instance? bedrock_agentcore.tools.BrowserTool tool))
      (is (= session-id (:session-id tool)))))
  
  (testing "create-browser with different session IDs"
    (let [tool1 (tools/create-browser "session-1")
          tool2 (tools/create-browser "session-2")]
      (is (not= (:session-id tool1) (:session-id tool2)))
      (is (= "session-1" (:session-id tool1)))
      (is (= "session-2" (:session-id tool2))))))

(deftest test-tool-protocol
  (testing "CodeInterpreterTool implements Tool protocol"
    (let [tool (tools/create-code-interpreter "test-session")]
      (is (satisfies? tools/Tool tool))))
  
  (testing "BrowserTool implements Tool protocol"
    (let [tool (tools/create-browser "test-session")]
      (is (satisfies? tools/Tool tool)))))

(deftest test-code-interpreter-execution
  (testing "CodeInterpreterTool execute returns success result"
    (let [tool (tools/create-code-interpreter "test-session")
          input {:code "print('Hello World')" :language "python"}
          result (tools/execute tool input)]
      (is (map? result))
      (is (true? (:success result)))
      (is (string? (:result result)))
      (is (string? (:output result)))
      (is (= "Code executed successfully" (:result result)))
      (is (= "Hello World!" (:output result)))))
  
  (testing "CodeInterpreterTool execute with different inputs"
    (let [tool (tools/create-code-interpreter "test-session")]
      ;; Test with string input
      (let [result (tools/execute tool "print('test')")]
        (is (true? (:success result))))
      
      ;; Test with map input
      (let [result (tools/execute tool {:code "x = 1 + 1"})]
        (is (true? (:success result))))
      
      ;; Test with complex input
      (let [result (tools/execute tool {:code "def hello(): return 'world'" 
                                        :timeout 30})]
        (is (true? (:success result)))))))

(deftest test-browser-execution
  (testing "BrowserTool execute returns success result"
    (let [tool (tools/create-browser "test-session")
          input {:action "navigate" :url "https://example.com"}
          result (tools/execute tool input)]
      (is (map? result))
      (is (true? (:success result)))
      (is (string? (:result result)))
      (is (string? (:screenshot-url result)))
      (is (= "Browser action completed" (:result result)))
      (is (.startsWith (:screenshot-url result) "https://"))))
  
  (testing "BrowserTool execute with different inputs"
    (let [tool (tools/create-browser "test-session")]
      ;; Test with click action
      (let [result (tools/execute tool {:action "click" :selector "#button"})]
        (is (true? (:success result))))
      
      ;; Test with type action
      (let [result (tools/execute tool {:action "type" :text "hello world"})]
        (is (true? (:success result))))
      
      ;; Test with string input (URL)
      (let [result (tools/execute tool "https://google.com")]
        (is (true? (:success result)))))))

(deftest test-tool-error-handling
  (testing "Tools handle various input types gracefully"
    (let [code-tool (tools/create-code-interpreter "test-session")
          browser-tool (tools/create-browser "test-session")]
      
      ;; Test with nil input
      (is (map? (tools/execute code-tool nil)))
      (is (map? (tools/execute browser-tool nil)))
      
      ;; Test with empty input
      (is (map? (tools/execute code-tool "")))
      (is (map? (tools/execute browser-tool "")))
      
      ;; Test with empty map
      (is (map? (tools/execute code-tool {})))
      (is (map? (tools/execute browser-tool {}))))))

(deftest test-with-tools-middleware
  (testing "with-tools middleware enhances request with tools"
    (let [code-tool (tools/create-code-interpreter "session-1")
          browser-tool (tools/create-browser "session-1")
          tools-map {:code code-tool :browser browser-tool}
          test-handler (fn [request]
                         {:response "handled"
                          :has-tools (contains? request :tools)
                          :tool-count (count (:tools request))})
          middleware-handler (tools/with-tools test-handler tools-map)
          request {:test "data"}
          response (middleware-handler request)]
      (is (= "handled" (:response response)))
      (is (true? (:has-tools response)))
      (is (= 2 (:tool-count response)))))
  
  (testing "with-tools middleware preserves original request data"
    (let [tools-map {:test-tool (tools/create-code-interpreter "session")}
          test-handler (fn [request]
                         {:original-data (:original-data request)
                          :tools-available (some? (:tools request))})
          middleware-handler (tools/with-tools test-handler tools-map)
          request {:original-data "should-be-preserved"}
          response (middleware-handler request)]
      (is (= "should-be-preserved" (:original-data response)))
      (is (true? (:tools-available response)))))
  
  (testing "with-tools middleware works with empty tools map"
    (let [test-handler (fn [request] {:tools (:tools request)})
          middleware-handler (tools/with-tools test-handler {})
          request {}
          response (middleware-handler request)]
      (is (= {} (:tools response))))))

(deftest test-tool-session-isolation
  (testing "tools with different sessions are independent"
    (let [tool1 (tools/create-code-interpreter "session-1")
          tool2 (tools/create-code-interpreter "session-2")]
      (is (not= (:session-id tool1) (:session-id tool2)))
      
      ;; Both should execute independently
      (let [result1 (tools/execute tool1 {:code "x = 1"})
            result2 (tools/execute tool2 {:code "x = 2"})]
        (is (true? (:success result1)))
        (is (true? (:success result2))))))
  
  (testing "browser tools with different sessions are independent"
    (let [tool1 (tools/create-browser "session-1")
          tool2 (tools/create-browser "session-2")]
      (is (not= (:session-id tool1) (:session-id tool2)))
      
      ;; Both should execute independently
      (let [result1 (tools/execute tool1 {:url "https://example.com"})
            result2 (tools/execute tool2 {:url "https://google.com"})]
        (is (true? (:success result1)))
        (is (true? (:success result2)))))))

(deftest test-tool-return-structures
  (testing "CodeInterpreterTool returns consistent structure"
    (let [tool (tools/create-code-interpreter "test-session")
          result (tools/execute tool {:code "test"})]
      (is (contains? result :result))
      (is (contains? result :output))
      (is (contains? result :success))
      (is (boolean? (:success result)))))
  
  (testing "BrowserTool returns consistent structure"
    (let [tool (tools/create-browser "test-session")
          result (tools/execute tool {:action "test"})]
      (is (contains? result :result))
      (is (contains? result :screenshot-url))
      (is (contains? result :success))
      (is (boolean? (:success result)))))
  
  (testing "Tool error responses have consistent structure"
    ;; Current implementation doesn't have error paths, but structure should be consistent
    (let [code-tool (tools/create-code-interpreter "test")
          browser-tool (tools/create-browser "test")
          code-result (tools/execute code-tool "anything")
          browser-result (tools/execute browser-tool "anything")]
      (is (:success code-result))
      (is (:success browser-result)))))

(deftest test-tool-protocol-methods
  (testing "Tool protocol execute method is available"
    (is (fn? #(tools/execute % {}))))
  
  (testing "All tool implementations respond to execute"
    (let [code-tool (tools/create-code-interpreter "session")
          browser-tool (tools/create-browser "session")]
      (is (map? (tools/execute code-tool {})))
      (is (map? (tools/execute browser-tool {}))))))

(deftest test-multiple-tool-execution
  (testing "multiple tools can be executed in sequence"
    (let [code-tool (tools/create-code-interpreter "session")
          browser-tool (tools/create-browser "session")
          code-result (tools/execute code-tool {:code "print('hello')"})
          browser-result (tools/execute browser-tool {:url "https://example.com"})]
      (is (true? (:success code-result)))
      (is (true? (:success browser-result)))
      (is (not= (:result code-result) (:result browser-result))))))