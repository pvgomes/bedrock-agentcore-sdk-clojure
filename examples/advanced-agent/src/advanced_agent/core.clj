(ns advanced-agent.core
  (:require [bedrock-agentcore.core :as agentcore]
            [bedrock-agentcore.memory :as memory]
            [bedrock-agentcore.tools :as tools]
            [clojure.tools.logging :as log])
  (:gen-class))

(def memory-client (memory/create-memory-client))

(defn process-tool-request [tools-map action input session-id]
  "Process a tool request and return the result"
  (case action
    "code" 
    (let [result (tools/execute (:code tools-map) input)]
      {:tool-used "code-interpreter"
       :input input
       :result result})
    
    "browse"
    (let [result (tools/execute (:browser tools-map) input)]
      {:tool-used "browser"
       :input input
       :result result})
    
    {:tool-used "none"
     :message "No valid tool action specified"}))

(defn advanced-agent [request]
  "An advanced agent with memory, tools, and comprehensive logging"
  (let [context (agentcore/get-request-context)
        session-id (:session-id context)
        namespace "advanced-agent"
        prompt (:prompt request)
        action (:action request)
        tool-input (:input request)]
    
    (log/info "Processing request" {:session-id session-id 
                                    :action action
                                    :has-prompt (some? prompt)})
    
    ;; Retrieve past memories
    (let [memories (memory/retrieve-memory memory-client namespace session-id)
          tools-map {:code (tools/create-code-interpreter session-id)
                     :browser (tools/create-browser session-id)}
          
          ;; Process tools if action is specified
          tool-result (when action
                        (process-tool-request tools-map action tool-input session-id))
          
          ;; Create response based on whether tools were used
          response-text (cond
                          tool-result 
                          (str "I executed the " (:tool-used tool-result) " tool. " 
                               "Result: " (pr-str (:result tool-result)))
                          
                          prompt
                          (str "I understand you said: \"" prompt "\". "
                               "I have " (count (:memories memories)) " memories from our conversation. "
                               "You can ask me to execute code with action='code' or browse with action='browse'.")
                          
                          :else
                          "Hello! I'm an advanced agent with memory and tools. Send me a prompt or use actions: 'code' or 'browse'.")]
      
      ;; Store the current interaction in memory
      (memory/store-memory memory-client namespace session-id
                          {:prompt prompt
                           :action action
                           :tool-result tool-result
                           :timestamp (System/currentTimeMillis)
                           :response-preview (take 100 response-text)})
      
      (log/info "Response generated" {:session-id session-id
                                      :memory-count (count (:memories memories))
                                      :tool-used (get tool-result :tool-used "none")})
      
      {:response response-text
       :memory-count (count (:memories memories))
       :available-tools (keys tools-map)
       :session-id session-id
       :namespace namespace
       :tool-result tool-result
       :context {:has-memories (> (count (:memories memories)) 0)
                 :recent-memories (take 2 (reverse (:memories memories)))}})))

(defn -main [& args]
  (println "Starting advanced agent...")
  (log/info "Advanced agent initializing")
  
  (let [app (-> (agentcore/create-app)
                (agentcore/entrypoint advanced-agent)
                (agentcore/add-middleware (memory/with-memory memory-client "advanced-agent")))]
    (agentcore/run-app app {:port 8080})
    (println "Advanced agent running on port 8080")
    (log/info "Advanced agent started successfully" {:port 8080})))