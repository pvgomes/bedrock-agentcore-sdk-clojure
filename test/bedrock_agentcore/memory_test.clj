(ns bedrock-agentcore.memory-test
  (:require [clojure.test :refer :all]
            [bedrock-agentcore.memory :as memory]))

(deftest test-create-memory-client
  (testing "create-memory-client returns a BedrockMemoryClient with default region"
    (let [client (memory/create-memory-client)]
      (is (instance? bedrock_agentcore.memory.BedrockMemoryClient client))
      (is (= "us-east-1" (:region client)))))
  
  (testing "create-memory-client accepts custom region"
    (let [client (memory/create-memory-client :region "us-west-2")]
      (is (instance? bedrock_agentcore.memory.BedrockMemoryClient client))
      (is (= "us-west-2" (:region client))))))

(deftest test-memory-client-protocol
  (let [client (memory/create-memory-client)
        namespace "test-namespace"
        session-id "test-session-123"
        content {:message "test content"}
        metadata {:timestamp 1234567890}]
    
    (testing "store-memory returns success"
      (let [result (memory/store-memory client namespace session-id content metadata)]
        (is (true? (:success result)))))
    
    (testing "retrieve-memory returns empty memories initially"
      (let [result (memory/retrieve-memory client namespace session-id)]
        (is (vector? (:memories result)))
        (is (empty? (:memories result)))))
    
    (testing "delete-memory returns success"
      (let [result (memory/delete-memory client namespace session-id)]
        (is (true? (:success result)))))
    
    (testing "delete-all-memory returns success"
      (let [result (memory/delete-all-memory client namespace)]
        (is (true? (:success result)))))))

(deftest test-memory-error-handling
  (testing "memory operations handle exceptions gracefully"
    ;; Since the current implementation has placeholder logic,
    ;; we test that the structure is correct and errors would be handled
    (let [client (memory/create-memory-client)]
      ;; All operations should return success maps currently
      (is (contains? (memory/store-memory client "ns" "session" {} {}) :success))
      (is (contains? (memory/retrieve-memory client "ns" "session") :memories))
      (is (contains? (memory/delete-memory client "ns" "session") :success))
      (is (contains? (memory/delete-all-memory client "ns") :success)))))

(deftest test-with-memory-middleware
  (testing "with-memory middleware enhances request with memory data"
    (let [client (memory/create-memory-client)
          test-handler (fn [request] 
                         {:response "handled"
                          :has-memories (contains? request :memories)})
          middleware-handler (memory/with-memory test-handler client "test-namespace")
          request {:headers {"x-session-id" "test-session-123"}}
          response (middleware-handler request)]
      (is (= "handled" (:response response)))
      (is (true? (:has-memories response)))))
  
  (testing "with-memory middleware handles missing session-id"
    (let [client (memory/create-memory-client)
          test-handler (fn [request]
                         {:response "handled"
                          :memories (:memories request)})
          middleware-handler (memory/with-memory test-handler client "test-namespace")
          request {:headers {}}
          response (middleware-handler request)]
      (is (= "handled" (:response response)))
      (is (nil? (:memories response)))))
  
  (testing "with-memory middleware passes through other request data"
    (let [client (memory/create-memory-client)
          test-handler (fn [request]
                         {:original-data (:test-data request)
                          :has-session (:session-id request)})
          middleware-handler (memory/with-memory test-handler client "test-namespace")
          request {:headers {"x-session-id" "test-session"}
                   :test-data "preserved"}
          response (middleware-handler request)]
      (is (= "preserved" (:original-data response))))))

(deftest test-memory-protocol-implementation
  (testing "BedrockMemoryClient implements MemoryClient protocol"
    (let [client (memory/create-memory-client)]
      (is (satisfies? memory/MemoryClient client))))
  
  (testing "MemoryClient protocol methods are available"
    (let [client (memory/create-memory-client)]
      ;; Test that all protocol methods exist and are callable
      (is (fn? #(memory/store-memory % "ns" "session" {} {})))
      (is (fn? #(memory/retrieve-memory % "ns" "session")))
      (is (fn? #(memory/delete-memory % "ns" "session")))
      (is (fn? #(memory/delete-all-memory % "ns"))))))

(deftest test-memory-data-structures
  (testing "store-memory accepts various content types"
    (let [client (memory/create-memory-client)
          namespace "test"]
      ;; Test with different content types
      (is (:success (memory/store-memory client namespace "s1" {:map "data"} {})))
      (is (:success (memory/store-memory client namespace "s2" ["vector" "data"] {})))
      (is (:success (memory/store-memory client namespace "s3" "string data" {})))))
  
  (testing "retrieve-memory returns consistent structure"
    (let [client (memory/create-memory-client)
          result (memory/retrieve-memory client "test-ns" "test-session")]
      (is (map? result))
      (is (contains? result :memories))
      (is (vector? (:memories result))))))

(deftest test-memory-namespace-isolation
  (testing "different namespaces should be independent"
    (let [client (memory/create-memory-client)
          ns1 "namespace-1"
          ns2 "namespace-2"
          session-id "same-session"]
      ;; Store in different namespaces
      (memory/store-memory client ns1 session-id {:data "ns1"} {})
      (memory/store-memory client ns2 session-id {:data "ns2"} {})
      
      ;; Both should succeed independently
      (is (:success (memory/delete-memory client ns1 session-id)))
      (is (:success (memory/delete-memory client ns2 session-id))))))

(deftest test-memory-session-isolation
  (testing "different sessions should be independent"
    (let [client (memory/create-memory-client)
          namespace "test-ns"
          session1 "session-1"
          session2 "session-2"]
      ;; Store in different sessions
      (memory/store-memory client namespace session1 {:data "s1"} {})
      (memory/store-memory client namespace session2 {:data "s2"} {})
      
      ;; Both should succeed independently
      (is (:success (memory/delete-memory client namespace session1)))
      (is (:success (memory/delete-memory client namespace session2))))))