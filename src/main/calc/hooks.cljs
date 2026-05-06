(ns calc.hooks
  "Custom hooks for re-frame + uix integration."
  (:require [re-frame.core :as rf]
            [uix.hooks.alpha :as hooks]))

(defn use-subscribe
  "React hook that subscribes to a re-frame subscription.
  Uses uix's use-batched-subscribe for concurrent React compatibility.
  Usage: (let [val (use-subscribe [:my-sub])] ...)"
  [query-vec]
  (let [sub         (rf/subscribe query-vec)
        subscribe   (hooks/use-batched-subscribe sub)
        get-snapshot (fn [] @sub)]
    (hooks/use-sync-external-store subscribe get-snapshot)))
