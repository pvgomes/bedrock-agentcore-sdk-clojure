(defproject memory-agent-example "1.0.0"
  :description "Memory Agent example for Bedrock AgentCore SDK"
  :dependencies [[org.clojure/clojure "1.11.1"]
                 [org.clojars.pvgomes/bedrock-agentcore "1.0.0"]]
  :main ^:skip-aot memory-agent.core
  :target-path "target/%s"
  :profiles {:uberjar {:aot :all
                       :jvm-opts ["-Dclojure.compiler.direct-linking=true"]}})