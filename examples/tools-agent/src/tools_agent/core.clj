(ns tools-agent.core
  (:require [bedrock-agentcore.core :as agentcore]
            [bedrock-agentcore.tools :as tools])
  (:gen-class))

(defn tool-agent [request]
  "An agent that can execute code and browse the web"
  (let [context (agentcore/get-request-context)
        session-id (:session-id context)
        action (:action request)
        code-tool (tools/create-code-interpreter session-id)
        browser-tool (tools/create-browser session-id)]
    
    (case action
      "code" 
      (let [code (:code request)
            result (tools/execute code-tool code)]
        {:response "Code executed successfully"
         :action "code"
         :input code
         :result result
         :session-id session-id})
      
      "browse" 
      (let [url (:url request)
            result (tools/execute browser-tool url)]
        {:response "Web page browsed successfully"
         :action "browse"
         :input url
         :result result
         :session-id session-id})
      
      "help"
      {:response "Available actions: 'code' (execute code), 'browse' (browse URL), 'help' (show this help)"
       :available-actions ["code" "browse" "help"]
       :examples {:code {:action "code" :code "print('Hello, World!')"}
                  :browse {:action "browse" :url "https://example.com"}}
       :session-id session-id}
      
      ;; Default case
      {:response "Unknown action. Available actions: code, browse, help"
       :available-actions ["code" "browse" "help"]
       :received-action action
       :session-id session-id})))

(defn -main [& args]
  (println "Starting tools agent...")
  (let [app (-> (agentcore/create-app)
                (agentcore/entrypoint tool-agent))]
    (agentcore/run-app app {:port 8080})
    (println "Tools agent running on port 8080")))