(ns calc.schema
  (:require [malli.core :as m]))

(def OptionParams
  "Schema for option input parameters."
  [:map {:closed true}
   [:stock      [:and :double [:> 0.0]]]
   [:strike     [:and :double [:> 0.0]]]
   [:time       [:and :double [:> 0.0]]]
   [:volatility [:and :double [:>= 0.0]]]
   [:rate       [:and :double [:>= 0.0]]]
   [:dir        [:enum :buy :sell]]
   [:quantity   [:and :double [:> 0.0]]]])

(def OptionType
  "Schema for call/put toggle."
  [:enum :call :put])

(def OptionResult
  "Schema for computed option results."
  [:map {:closed true}
   [:price       :double]
   [:delta       :double]
   [:gamma       :double]
   [:theta       :double]
   [:vega        :double]
   [:rho         :double]])

(def ^:const default-params
  "Default option parameters for app-db init."
  {:stock      100.0
   :strike     100.0
   :time       1.0
   :volatility 0.2
   :rate       0.05
   :dir        :buy
   :quantity   1.0})

(def ^:const default-type :call)

(defn validate-params
  "Validate params against OptionParams schema. Returns nil or error string."
  [params]
  (when-not (m/validate OptionParams params)
    "Invalid parameters — all numeric fields must be positive, volatility and rate non-negative."))

(defn validate-type
  "Validate option type."
  [opt-type]
  (when-not (m/validate OptionType opt-type)
    (str "Invalid option type: " opt-type ". Must be :call or :put.")))
