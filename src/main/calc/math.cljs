(ns calc.math)

;; ══════════════════════════════════════════════════════════════
;; Constants
;; ══════════════════════════════════════════════════════════════

(def ^:const pi     (.-PI js/Math))
(def ^:const sqrt2  (js/Math.sqrt 2))

(defn sqrt [x] (js/Math.sqrt x))
(defn exp  [x] (js/Math.exp x))
(defn ln   [x] (js/Math.log x))
(defn pow  [x e] (js/Math.pow x e))

;; ══════════════════════════════════════════════════════════════
;; Standard Normal PDF: N'(x) = (1/√(2π)) * e^(-x²/2)
;; ══════════════════════════════════════════════════════════════

(defn pdf-normal [x]
  (/ (exp (- (/ (* x x) 2.0)))
     (sqrt (* 2.0 pi))))

;; ══════════════════════════════════════════════════════════════
;; Standard Normal CDF — Abramowitz & Stegun approximation
;; |ε| < 7.5 × 10⁻⁸
;; ══════════════════════════════════════════════════════════════

(def ^:private a1 0.319381530)
(def ^:private a2 -0.356563782)
(def ^:private a3 1.781477937)
(def ^:private a4 -1.821255978)
(def ^:private a5 1.330274429)
(def ^:private p  0.2316419)

(defn cdf-normal [x]
  (if (neg? x)
    (- 1.0 (cdf-normal (- x)))
    (let [t  (/ 1.0 (+ 1.0 (* p x)))
          n  (pdf-normal x)
          tt (* t t)
          t3 (* tt t)
          t4 (* t3 t)
          t5 (* t4 t)
          b  (+ (* a1 t) (* a2 tt) (* a3 t3) (* a4 t4) (* a5 t5))]
      (- 1.0 (* n b)))))

;; ══════════════════════════════════════════════════════════════
;; Black-Scholes: intermediate values
;; ══════════════════════════════════════════════════════════════

(defn d1 [s k t sigma r]
  (/ (+ (ln (/ s k)) (* (+ r (/ (* sigma sigma) 2.0)) t))
     (* sigma (sqrt t))))

(defn d2 [s k t sigma r]
  (- (d1 s k t sigma r) (* sigma (sqrt t))))

;; ══════════════════════════════════════════════════════════════
;; Black-Scholes: Call & Put Prices
;; ══════════════════════════════════════════════════════════════

(defn call-price [s k t sigma r]
  (let [nd1 (cdf-normal (d1 s k t sigma r))
        nd2 (cdf-normal (d2 s k t sigma r))]
    (- (* s nd1) (* k (exp (- (* r t))) nd2))))

(defn put-price [s k t sigma r]
  (let [nd1 (cdf-normal (d1 s k t sigma r))
        nd2 (cdf-normal (d2 s k t sigma r))]
    (- (* k (exp (- (* r t))) (- 1.0 nd2))
       (* s (- 1.0 nd1)))))

;; ══════════════════════════════════════════════════════════════
;; The Greeks
;; ══════════════════════════════════════════════════════════════

(defn delta [s k t sigma r type]
  (let [nd1 (cdf-normal (d1 s k t sigma r))]
    (case type
      :call nd1
      :put  (- nd1 1.0))))

(defn gamma [s k t sigma r]
  (let [d1v (d1 s k t sigma r)
        nd1-prime (pdf-normal d1v)]
    (/ nd1-prime (* s sigma (sqrt t)))))

(defn theta [s k t sigma r type]
  (let [d1v    (d1 s k t sigma r)
        d2v    (d2 s k t sigma r)
        nd1p   (pdf-normal d1v)
        term1  (- (/ (* s nd1p sigma) (* 2.0 (sqrt t))))]
    (case type
      :call (+ term1 (- (* r k (exp (- (* r t))) (cdf-normal d2v))))
      :put  (+ term1 (* r k (exp (- (* r t))) (cdf-normal (- d2v)))))))

(defn vega [s k t sigma r]
  (let [d1v  (d1 s k t sigma r)
        nd1p (pdf-normal d1v)]
    (* s nd1p (sqrt t) 0.01)))  ;; ×0.01 for 1% change in vol

(defn rho [s k t sigma r type]
  (let [d2v (d2 s k t sigma r)
        nd2 (cdf-normal d2v)]
    (* k t (exp (- (* r t)))
       (case type
         :call nd2
         :put  (- nd2 1.0))
       0.01)))  ;; ×0.01 for 1% change in rate

;; ══════════════════════════════════════════════════════════════
;; Combined Result
;; ══════════════════════════════════════════════════════════════

(defn option-result [s k t sigma r type]
  (let [cp (case type :call (call-price s k t sigma r) :put (put-price s k t sigma r))]
    {:price  cp
     :delta  (delta s k t sigma r type)
     :gamma  (gamma s k t sigma r)
     :theta  (theta s k t sigma r type)
     :vega   (vega s k t sigma r)
     :rho    (rho s k t sigma r type)}))
