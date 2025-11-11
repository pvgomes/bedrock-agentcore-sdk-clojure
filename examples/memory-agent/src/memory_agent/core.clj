(ns memory-agent.core
  (:require [bedrock-agentcore.core :as agentcore]
            [bedrock-agentcore.memory :as memory])
  (:gen-class))

(def memory-client (memory/create-memory-client))

(defn memory-agent [request]
  "An agent that uses memory to remember conversations"
  (let [context (agentcore/get-request-context)
        session-id (:session-id context)
        namespace "memory-agent"
        user-input (:prompt request)]
    
    ;; Store conversation in memory
    (memory/store-memory memory-client namespace session-id
                        {:user-input user-input
                         :timestamp (System/currentTimeMillis)
                         :request-type (or (:type request) "chat")})
    
    ;; Retrieve past conversations
    (let [memories (memory/retrieve-memory memory-client namespace session-id)
          memory-count (count (:memories memories))]
      {:response (str "I remember our past conversations! You said: \"" 
                     user-input "\" and this is message #" memory-count 
                     " in our session.")
       :memory-count memory-count
       :session-id session-id
       :namespace namespace
       :past-memories (take 3 (reverse (:memories memories)))})))

(defn -main [& args]
  (println "Starting memory agent...")
  (let [app (-> (agentcore/create-app)
                (agentcore/entrypoint memory-agent)
                (agentcore/add-middleware (memory/with-memory memory-client "memory-agent")))]
    (agentcore/run-app app {:port 8080})
    (println "Memory agent running on port 8080")))