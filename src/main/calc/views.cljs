(ns calc.views
  (:require [re-frame.core :as rf]
            [uix.core :refer [defui $]]
            [calc.hooks :refer [use-subscribe]]))

;; ══════════════════════════════════════════════════════════════
;; Shared helpers
;; ══════════════════════════════════════════════════════════════

(defn- safe-num [n]
  (if (js/isFinite n) n 0))

(defn- fmt-num [n & [decimals]]
  (let [d (or decimals 4)]
    (.toFixed (safe-num n) d)))

(defn- fmt-currency [n]
  (str "$" (fmt-num n 2)))

;; ══════════════════════════════════════════════════════════════
;; Page Header
;; ══════════════════════════════════════════════════════════════

(defui header []
  ($ :header.header
    ($ :h1.title "Options Visualizer")
    ($ :p.subtitle "Black-Scholes pricing & Greeks")))

;; ══════════════════════════════════════════════════════════════
;; Input Panel
;; ══════════════════════════════════════════════════════════════

(defui param-field [{:keys [label field-key value step min]}]
  (let [input-id (str "param-" (name field-key))]
    ($ :div.field
      ($ :label.field-label {:for input-id} label)
      ($ :input.field-input
        {:id        input-id
         :type      "number"
         :value     value
         :step      (or step 0.01)
         :min       (or min 0.0001)
                   :on-change #(rf/dispatch [:update-param field-key (js/parseFloat (.. % -target -value))])}))))

(defui type-toggle [{:keys [opt-type on-change]}]
  ($ :div.type-toggle
    ($ :button.toggle-btn
      {:class    (when (= :call opt-type) "active")
       :on-click #(on-change :call)}
      "Call")
    ($ :button.toggle-btn
      {:class    (when (= :put opt-type) "active")
       :on-click #(on-change :put)}
      "Put")))

(defui dir-toggle [{:keys [dir on-change]}]
  ($ :div.dir-toggle
    ($ :button.toggle-btn
      {:class    (when (= :buy dir) "active")
       :on-click #(on-change :buy)}
      "Buy")
    ($ :button.toggle-btn
      {:class    (when (= :sell dir) "active")
       :on-click #(on-change :sell)}
      "Sell")))

(defui input-panel []
  (let [params   (use-subscribe [:params])
        opt-type (use-subscribe [:opt-type])]
    ($ :section.input-panel
      ($ :h2.section-title "Parameters")
      ($ param-field {:label "Stock Price"     :field-key :stock      :value (:stock params)})
      ($ param-field {:label "Strike"          :field-key :strike     :value (:strike params)})
      ($ param-field {:label "Time (years)"    :field-key :time       :value (:time params) :step 0.01})
      ($ param-field {:label "Volatility (%)"  :field-key :volatility :value (:volatility params)})
      ($ param-field {:label "Rate (%)"        :field-key :rate       :value (:rate params) :step 0.001})
      ($ :div.field
        ($ :label.field-label "Quantity")
        ($ :input.field-input
          {:type      "number"
           :value     (:quantity params)
           :step      1
           :min       0.0001
           :on-change #(rf/dispatch [:update-param :quantity (js/parseFloat (.. % -target -value))])}))
      ($ :div.field
        ($ :label.field-label "Type")
        ($ type-toggle {:opt-type  opt-type
                        :on-change #(rf/dispatch [:set-opt-type %])}))
      ($ :div.field
        ($ :label.field-label "Direction")
        ($ dir-toggle {:dir       (:dir params)
                       :on-change #(rf/dispatch [:update-param :dir %])})))))

;; ══════════════════════════════════════════════════════════════
;; Results Panel — Greek tiles
;; ══════════════════════════════════════════════════════════════

(defui greek-tile [{:keys [label symbol value description format]}]
  ($ :div.greek-tile
    ($ :span.greek-label label)
    ($ :span.greek-symbol symbol)
    ($ :span.greek-value (cond
                           (= format :currency) (fmt-currency value)
                           (= format :percent)  (str (fmt-num (* value 100) 2) "%")
                           (= format :int)      (str (js/Math.round value))
                           :else                (fmt-num value)))
    (when description
      ($ :span.greek-desc description))))

(defui results-panel []
  (let [result (use-subscribe [:result])]
    ($ :section.results-panel
      ($ :h2.section-title "Results")
      ($ :div.price-card
        ($ :span.price-label "Option Price")
        ($ :span.price-value (fmt-currency (:price result)))
        ($ :span.price-premium
          (str "Total: " (fmt-currency (:premium result)))))
      ($ :div.greeks-grid
        ($ greek-tile {:label "Delta" :symbol "\u0394" :value (:delta result) :description "per $1 spot change"})
        ($ greek-tile {:label "Gamma" :symbol "\u0393" :value (:gamma result) :description "rate of delta change"})
        ($ greek-tile {:label "Theta" :symbol "\u0398" :value (:theta result) :description "time decay per year"})
        ($ greek-tile {:label "Vega"  :symbol "\u03BD" :value (:vega result)  :description "per 1% vol change"})
        ($ greek-tile {:label "Rho"   :symbol "\u03C1" :value (:rho result)   :description "per 1% rate change"}))
      ($ :div.metrics-row
        ($ :div.metric-item
          ($ :span.metric-label "Break Even")
          ($ :span.metric-value (fmt-currency (:break-even result))))
        ($ :div.metric-item
          ($ :span.metric-label "Max Profit")
          ($ :span.metric-value (if (js/isFinite (:max-profit result))
                                (fmt-currency (:max-profit result))
                                "Unlimited")))
        ($ :div.metric-item
          ($ :span.metric-label "Max Loss")
          ($ :span.metric-value (if (js/isFinite (:max-loss result))
                                (fmt-currency (:max-loss result))
                                "Unlimited")))))))

;; ══════════════════════════════════════════════════════════════
;; Payoff Chart (SVG)
;; ══════════════════════════════════════════════════════════════

(def ^:const chart-width  500)
(def ^:const chart-height 300)
(def ^:const chart-pad    40)

(defui payoff-chart []
  (let [points   (use-subscribe [:payoff-points])
        params   (use-subscribe [:params])
        spots    (mapv :spot points)
        pnls     (mapv :pnl  points)
        valid?   (and (every? js/isFinite spots)
                      (every? js/isFinite pnls)
                      (js/isFinite (:stock params))
                      (js/isFinite (:strike params)))]
    (if-not valid?
      ($ :svg.payoff-chart
        {:viewBox (str "0 0 " chart-width " " chart-height)
         :xmlns   "http://www.w3.org/2000/svg"}
        ($ :text {:x (/ chart-width 2) :y (/ chart-height 2)
                  :text-anchor "middle" :class "chart-label"}
          "Valid parameters needed for chart"))
      (let [min-s    (apply min spots)
            max-s    (apply max spots)
            min-p    (min -20 (apply min pnls))
            max-p    (max 20  (apply max pnls))
            x-scale  (fn [s]
                       (+ chart-pad (* (- s min-s) (/ (- chart-width (* 2 chart-pad)) (- max-s min-s)))))
            y-scale  (fn [p]
                       (+ chart-pad (* (- max-p p)   (/ (- chart-height (* 2 chart-pad)) (- max-p min-p)))))
            zero-y   (y-scale 0)
            spot-x   (x-scale (:stock params))
            path-d   (str "M " (x-scale (first spots)) " " (y-scale (first pnls))
                          (apply str (map (fn [s p] (str " L " (x-scale s) " " (y-scale p)))
                                          (rest spots) (rest pnls))))]
        ($ :svg.payoff-chart
          {:viewBox (str "0 0 " chart-width " " chart-height)
           :xmlns   "http://www.w3.org/2000/svg"}
          ($ :line {:x1 chart-pad :y1 zero-y
                    :x2 (- chart-width chart-pad) :y2 zero-y
                    :stroke "#e0e0e0" :stroke-width "1"})
          ($ :path {:d path-d :fill "none" :stroke "#4a90d9" :stroke-width "2"})
          ($ :line {:x1 spot-x :y1 chart-pad :x2 spot-x :y2 (- chart-height chart-pad)
                    :stroke "#b0b0b0" :stroke-width "1" :stroke-dasharray "4,4"})
          ($ :circle {:cx spot-x :cy (y-scale 0) :r 4 :fill "#4a90d9"})
          ($ :text {:x (x-scale (:strike params)) :y (- chart-height chart-pad) :dy 20
                    :text-anchor "middle" :class "chart-label"}
            (str "K=" (fmt-num (:strike params) 0)))
          ($ :text {:x spot-x :y chart-pad :dy -10
                    :text-anchor "middle" :class "chart-label"}
            (str "S=" (fmt-num (:stock params) 0))))))))

;; ══════════════════════════════════════════════════════════════
;; Error Banner
;; ══════════════════════════════════════════════════════════════

(defui error-banner []
  (let [error (use-subscribe [:error])]
    (when error
      ($ :div.error-banner
        ($ :span error)))))

;; ══════════════════════════════════════════════════════════════
;; App Shell
;; ══════════════════════════════════════════════════════════════

(defui app []
  ($ :div.app-shell
    ($ header)
    ($ error-banner)
    ($ :main.main-layout
      ($ input-panel)
      ($ results-panel))
    ($ payoff-chart)))
