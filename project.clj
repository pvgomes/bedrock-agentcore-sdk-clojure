(defproject org.clojars.pvgomes/bedrock-agentcore "1.0.0"
  :description "Unofficial Bedrock AgentCore SDK for Clojure"
  :url "https://github.com/pvgomes/bedrock-agentcore-sdk-clojure"
  :license {:name "Apache License 2.0"
            :url "http://www.apache.org/licenses/LICENSE-2.0"}
  :dependencies [[org.clojure/clojure "1.11.1"]
                 [ring/ring-core "1.10.0"]
                 [ring/ring-jetty-adapter "1.10.0"]
                 [ring/ring-json "0.5.1"]
                 [cheshire "5.11.0"]
                 [compojure "1.7.0"]
                 [org.clojure/tools.logging "1.2.4"]
                 [amazonica "0.3.161"]
                 ;; Test dependencies
                 [ring/ring-mock "0.4.0" :scope "test"]]
  :repositories [["clojars" {:url "https://repo.clojars.org/"
                             :sign-releases false}]]
  :deploy-repositories [["clojars" {:url "https://repo.clojars.org/"
                                    :username :env/clojars_username
                                    :password :env/clojars_password
                                    :sign-releases false}]]
  :main ^:skip-aot bedrock-agentcore.core
  :target-path "target/%s"
  :profiles {:uberjar {:aot :all
                       :jvm-opts ["-Dclojure.compiler.direct-linking=true"]}})