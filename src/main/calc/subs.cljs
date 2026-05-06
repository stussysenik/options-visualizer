(ns calc.subs
  (:require [re-frame.core :as rf]
            [calc.math :as math]))

(rf/reg-sub
 :params
 (fn [db _]
   (:params db)))

(rf/reg-sub
 :opt-type
 (fn [db _]
   (:opt-type db)))

(rf/reg-sub
 :error
 (fn [db _]
   (:error db)))

(rf/reg-sub
 :result
 :<- [:params]
 :<- [:opt-type]
 (fn [[{:keys [stock strike time volatility rate] :as params} opt-type] _]
   (let [{:keys [price delta gamma theta vega rho]}
         (math/option-result stock strike time volatility rate opt-type)
         premium (* price (:quantity params))
         sign    (if (= :buy (:dir params)) 1 -1)]
     {:price       price
      :premium     premium
      :delta       delta
      :gamma       gamma
      :theta       theta
      :vega        vega
      :rho         rho
      :break-even  (case opt-type
                     :call (+ strike price)
                     :put  (- strike price))
      :max-profit  (case (:dir params)
                     :buy  js/Infinity
                     :sell premium)
      :max-loss    (case (:dir params)
                     :buy  premium
                     :sell js/Infinity)
      :dir         (:dir params)
      :quantity    (:quantity params)})))

(rf/reg-sub
 :payoff-points
 :<- [:params]
 :<- [:opt-type]
 (fn [[{:keys [stock strike time volatility rate] :as params} opt-type] _]
   (let [spots (range (max 1 (- strike 50))
                      (+ strike 51)
                      1)
         points (mapv (fn [s]
                        (let [price (case opt-type
                                      :call (math/call-price s strike time volatility rate)
                                      :put  (math/put-price s strike time volatility rate))
                              payoff  (case opt-type
                                        :call (max 0 (- s strike))
                                        :put  (max 0 (- strike s)))
                              pnl     (case (:dir params)
                                        :buy  (- payoff price)
                                        :sell (- price payoff))]
                          {:spot s
                           :price price
                           :pnl   pnl}))
                      spots)]
     points)))
