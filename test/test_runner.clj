(ns test-runner
  (:require [clojure.test :as test]))

(defn run-all-tests []
  (println "Running all Bedrock AgentCore SDK tests...")
  (let [result (test/run-all-tests #"bedrock-agentcore.*test")]
    (if (zero? (:fail result))
      (do
        (println "\n✅ All tests passed!")
        (println (format "Ran %d tests with %d assertions" 
                        (:test result) (:pass result)))
        0)
      (do
        (println "\n❌ Some tests failed!")
        (println (format "Ran %d tests: %d passed, %d failed, %d errors"
                        (:test result) (:pass result) (:fail result) (:error result)))
        1))))

(defn -main [& args]
  (System/exit (run-all-tests)))