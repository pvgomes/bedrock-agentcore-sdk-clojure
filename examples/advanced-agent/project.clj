(defproject advanced-agent-example "1.0.0"
  :description "Advanced Agent example for Bedrock AgentCore SDK with memory and tools"
  :dependencies [[org.clojure/clojure "1.11.1"]
                 [org.clojars.pvgomes/bedrock-agentcore "1.0.0"]
                 [org.clojure/tools.logging "1.2.4"]]
  :main ^:skip-aot advanced-agent.core
  :target-path "target/%s"
  :profiles {:uberjar {:aot :all
                       :jvm-opts ["-Dclojure.compiler.direct-linking=true"]}})