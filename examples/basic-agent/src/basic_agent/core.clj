(ns basic-agent.core
  (:require [bedrock-agentcore.core :as agentcore])
  (:gen-class))

(defn simple-agent [request]
  "A simple agent that greets users"
  {:response (str "Hello, " (get request "name" "World"))
   :timestamp (System/currentTimeMillis)
   :processed-request request})

(defn -main [& args]
  (println "Starting basic agent...")
  (let [app (-> (agentcore/create-app)
                (agentcore/entrypoint simple-agent))]
    (agentcore/run-app app {:port 8080})
    (println "Basic agent running on port 8080")))