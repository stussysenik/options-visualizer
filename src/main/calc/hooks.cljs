(ns calc.hooks
  "Custom hooks for re-frame + uix integration."
  (:require [re-frame.core :as rf]
            [uix.hooks.alpha :as hooks]))

(defn use-subscribe
  "React hook that subscribes to a re-frame subscription.
  Caches the subscription across renders to avoid infinite loops.
  Usage: (let [val (use-subscribe [:my-sub])] ...)"
  [query-vec]
  (let [query-str   (pr-str query-vec)
        prev-query  (hooks/use-ref nil)
        sub-ref     (hooks/use-ref nil)
        sub         (if (not= query-str (.-current prev-query))
                      (let [s (rf/subscribe query-vec)]
                        (set! (.-current prev-query) query-str)
                        (set! (.-current sub-ref) s)
                        s)
                      (.-current sub-ref))
        subscribe   (hooks/use-batched-subscribe sub)
        get-snapshot (hooks/use-callback (fn [] @(.-current sub-ref)) #js [])]
    (hooks/use-sync-external-store subscribe get-snapshot)))
