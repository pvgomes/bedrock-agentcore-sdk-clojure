(ns bedrock-agentcore.core
  (:require [ring.adapter.jetty :as jetty]
            [ring.middleware.json :as middleware]
            [compojure.core :refer :all]
            [compojure.route :as route]
            [clojure.tools.logging :as log]
            [cheshire.core :as json])
  (:gen-class))

(def ^:dynamic *request-context* nil)

(defrecord BedrockAgentCoreApp [entrypoint-fn middleware routes])

(defn create-app
  "Create a new Bedrock AgentCore application."
  []
  (->BedrockAgentCoreApp nil [] []))

(defn entrypoint
  "Define the main entrypoint function for the agent."
  [app handler-fn]
  (assoc app :entrypoint-fn handler-fn))

(defn add-middleware
  "Add middleware to the application."
  [app middleware-fn]
  (update app :middleware conj middleware-fn))

(defn- create-request-context
  "Create a request context from Ring request."
  [request]
  {:request-id (get-in request [:headers "x-request-id"] (str (random-uuid)))
   :session-id (get-in request [:headers "x-session-id"])
   :access-token (get-in request [:headers "x-access-token"])
   :authorization (get-in request [:headers "authorization"])
   :custom-headers (->> (:headers request)
                        (filter #(.startsWith (key %) "x-custom-"))
                        (into {}))})

(defn- ping-handler
  "Health check endpoint."
  [_]
  {:status 200
   :headers {"Content-Type" "application/json"}
   :body (json/generate-string {:status "healthy"})})

(defn- entrypoint-handler
  "Main entrypoint handler."
  [entrypoint-fn]
  (fn [request]
    (try
      (let [context (create-request-context request)
            body (:body request)]
        (binding [*request-context* context]
          (log/info "Processing request" {:request-id (:request-id context)
                                          :session-id (:session-id context)})
          (let [result (entrypoint-fn body)]
            {:status 200
             :headers {"Content-Type" "application/json"}
             :body (json/generate-string result)})))
      (catch Exception e
        (log/error e "Error processing request")
        {:status 500
         :headers {"Content-Type" "application/json"}
         :body (json/generate-string {:error "Internal server error"})}))))

(defn- create-routes
  "Create the application routes."
  [app]
  (routes
    (GET "/ping" [] ping-handler)
    (POST "/" [] (entrypoint-handler (:entrypoint-fn app)))
    (POST "/invoke" [] (entrypoint-handler (:entrypoint-fn app)))
    (route/not-found {:status 404
                      :headers {"Content-Type" "application/json"}
                      :body (json/generate-string {:error "Not found"})})))

(defn- apply-middleware
  "Apply all middleware to the handler."
  [handler middleware-fns]
  (reduce (fn [h m] (m h)) handler middleware-fns))

(defn create-handler
  "Create the main Ring handler."
  [app]
  (let [base-middleware [middleware/wrap-json-body
                         middleware/wrap-json-response]
        all-middleware (concat base-middleware (:middleware app))
        routes (create-routes app)]
    (apply-middleware routes all-middleware)))

(defn run-app
  "Start the Bedrock AgentCore application."
  ([app] (run-app app {}))
  ([app options]
   (let [port (get options :port 8080)
         host (get options :host "0.0.0.0")
         handler (create-handler app)]
     (log/info "Starting Bedrock AgentCore app on" {:host host :port port})
     (jetty/run-jetty handler {:port port :host host :join? false}))))

(defn get-request-context
  "Get the current request context."
  []
  *request-context*)

(defn -main
  "Main entry point."
  [& args]
  (println "Bedrock AgentCore SDK for Clojure"))