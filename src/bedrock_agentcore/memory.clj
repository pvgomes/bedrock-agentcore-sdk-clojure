(ns bedrock-agentcore.memory
  (:require [amazonica.aws.bedrock :as bedrock]
            [clojure.tools.logging :as log]
            [cheshire.core :as json]))

(defprotocol MemoryClient
  (store-memory [this namespace session-id content metadata])
  (retrieve-memory [this namespace session-id])
  (delete-memory [this namespace session-id])
  (delete-all-memory [this namespace]))

(defrecord BedrockMemoryClient [region]
  MemoryClient
  (store-memory [this namespace session-id content metadata]
    (try
      (log/info "Storing memory" {:namespace namespace :session-id session-id})
      ;; Implementation would call Bedrock Memory API
      {:success true}
      (catch Exception e
        (log/error e "Failed to store memory")
        {:success false :error (.getMessage e)})))
  
  (retrieve-memory [this namespace session-id]
    (try
      (log/info "Retrieving memory" {:namespace namespace :session-id session-id})
      ;; Implementation would call Bedrock Memory API
      {:memories []}
      (catch Exception e
        (log/error e "Failed to retrieve memory")
        {:success false :error (.getMessage e)})))
  
  (delete-memory [this namespace session-id]
    (try
      (log/info "Deleting memory" {:namespace namespace :session-id session-id})
      ;; Implementation would call Bedrock Memory API
      {:success true}
      (catch Exception e
        (log/error e "Failed to delete memory")
        {:success false :error (.getMessage e)})))
  
  (delete-all-memory [this namespace]
    (try
      (log/info "Deleting all memory" {:namespace namespace})
      ;; Implementation would call Bedrock Memory API
      {:success true}
      (catch Exception e
        (log/error e "Failed to delete all memory")
        {:success false :error (.getMessage e)}))))

(defn create-memory-client
  "Create a new Bedrock Memory client."
  [& {:keys [region] :or {region "us-east-1"}}]
  (->BedrockMemoryClient region))

(defn with-memory
  "Add memory functionality to an agent handler."
  [handler memory-client namespace]
  (fn [request]
    (let [session-id (get-in request [:headers "x-session-id"])
          memories (when session-id
                     (retrieve-memory memory-client namespace session-id))
          enhanced-request (assoc request :memories memories)]
      (handler enhanced-request))))