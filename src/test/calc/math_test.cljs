(ns calc.math-test
  (:require [cljs.test :refer [deftest is testing]]
            [calc.math :as math]))

(defn- approx= [a b]
  (< (js/Math.abs (- a b)) 1e-3))

;; ── Standard Normal CDF ──────────────────────────────

(deftest test-cdf-normal
  (testing "CDF at zero is 0.5"
    (is (approx= 0.5 (math/cdf-normal 0.0))))
  (testing "CDF at ±1"
    (is (approx= 0.8413 (math/cdf-normal 1.0)))
    (is (approx= 0.1587 (math/cdf-normal -1.0))))
  (testing "CDF at ±2"
    (is (approx= 0.9772 (math/cdf-normal 2.0)))
    (is (approx= 0.0228 (math/cdf-normal -2.0))))
  (testing "CDF at extreme positive"
    (is (approx= 1.0 (math/cdf-normal 10.0))))
  (testing "CDF at extreme negative"
    (is (approx= 0.0 (math/cdf-normal -10.0)))))

;; ── Standard Normal PDF ──────────────────────────────

(deftest test-pdf-normal
  (testing "PDF at zero"
    (is (approx= 0.3989 (math/pdf-normal 0.0))))
  (testing "PDF at ±1"
    (is (approx= 0.2420 (math/pdf-normal 1.0)))
    (is (approx= 0.2420 (math/pdf-normal -1.0)))))

;; ── Black-Scholes d1 / d2 ──────────────────────────────

(deftest test-d1-d2
  (let [d1 (math/d1 100 100 1 0.2 0.05)
        d2 (math/d2 100 100 1 0.2 0.05)]
    (testing "d1 at-the-money"
      (is (approx= 0.35 d1)))
    (testing "d2 at-the-money"
      (is (approx= 0.15 d2)))
    (testing "d2 = d1 - σ√T"
      (is (approx= d2 (- d1 (* 0.2 (math/sqrt 1))))))))

;; ── Black-Scholes Pricing ──────────────────────────────

(deftest test-call-price
  (testing "ATM call ~10.45"
    (is (approx= 10.45 (math/call-price 100 100 1 0.2 0.05))))
  (testing "Deep OTM call ~0"
    (is (approx= 0.0 (math/call-price 10 100 1 0.2 0.05))))
  (testing "Deep ITM call ≥ intrinsic"
    (is (> (math/call-price 200 100 1 0.2 0.05) 95))))

(deftest test-put-price
  (testing "ATM put ~5.57"
    (is (approx= 5.574 (math/put-price 100 100 1 0.2 0.05)))))

(deftest test-put-call-parity
  (testing "C - P = S - K*e^(-rT)"
    (let [s 100 k 100 t 1 v 0.2 r 0.05
          c (math/call-price s k t v r)
          p (math/put-price s k t v r)
          parity (- c p)
          expected (- s (* k (math/exp (- (* r t)))))]
      (is (approx= expected parity)))))

;; ── Greeks ──────────────────────────────────────────────

(deftest test-delta
  (testing "ATM call delta ~0.637"
    (is (approx= 0.637 (math/delta 100 100 1 0.2 0.05 :call))))
  (testing "ATM put delta ~-0.363"
    (is (approx= -0.363 (math/delta 100 100 1 0.2 0.05 :put))))
  (testing "Deep ITM call delta ≈ 1"
    (is (> (math/delta 200 100 1 0.2 0.05 :call) 0.99)))
  (testing "Deep OTM call delta ≈ 0"
    (is (< (math/delta 10 100 1 0.2 0.05 :call) 0.01))))

(deftest test-gamma
  (testing "Gamma is always positive"
    (is (> (math/gamma 100 100 1 0.2 0.05) 0)))
  (testing "ATM gamma ~0.019"
    (is (approx= 0.019 (math/gamma 100 100 1 0.2 0.05)))))

(deftest test-theta
  (testing "ATM call theta is negative (time decay)"
    (is (< (math/theta 100 100 1 0.2 0.05 :call) 0))))

(deftest test-vega
  (testing "Vega is positive"
    (is (> (math/vega 100 100 1 0.2 0.05) 0)))
  (testing "ATM vega ~0.375 per 1% vol change"
    (is (approx= 0.375 (math/vega 100 100 1 0.2 0.05)))))

(deftest test-rho
  (testing "ATM call rho is positive"
    (is (> (math/rho 100 100 1 0.2 0.05 :call) 0)))
  (testing "ATM put rho is negative"
    (is (< (math/rho 100 100 1 0.2 0.05 :put) 0))))

;; ── Combined Result ──────────────────────────────────────

(deftest test-option-result
  (let [res (math/option-result 100 100 1 0.2 0.05 :call)]
    (testing "returns all keys"
      (is (contains? res :price))
      (is (contains? res :delta))
      (is (contains? res :gamma))
      (is (contains? res :theta))
      (is (contains? res :vega))
      (is (contains? res :rho)))
    (testing "price matches call-price"
      (is (approx= (:price res) (math/call-price 100 100 1 0.2 0.05))))))
