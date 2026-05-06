(ns calc.db
  (:require [calc.schema :as s]))

(def default-db
  "Default re-frame app-db."
  {:params     s/default-params
   :opt-type   s/default-type
   :error      nil})
