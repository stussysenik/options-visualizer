(ns calc.test-runner
  (:require [cljs.test :as t]
            [calc.math-test]))

(defn -main [& _args]
  (let [results (t/run-tests 'calc.math-test)]
    (let [failures (+ (:error results 0) (:fail results 0))]
      (.exit js/process failures))))
