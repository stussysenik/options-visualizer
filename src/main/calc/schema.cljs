(ns calc.schema
  (:require [malli.core :as m]))

(defn pos-double?
  "Returns a malli schema for a positive double."
  []
  [:double {:min 0.0 :exclusive true}])

(def OptionParams
  "Schema for option input parameters."
  [:map {:closed true}
   [:stock      pos-double?]
   [:strike     pos-double?]
   [:time       pos-double?]
   [:volatility pos-double?]
   [:rate       [:double {:min 0.0}]]
   [:dir        [:enum :buy :sell]]
   [:quantity   pos-double?]])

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
    (m/explain OptionParams params)))

(defn validate-type
  "Validate option type."
  [opt-type]
  (when-not (m/validate OptionType opt-type)
    (str "Invalid option type: " opt-type ". Must be :call or :put.")))
