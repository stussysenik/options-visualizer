(ns calc.hooks
  "Re-export official uix.re-frame/use-subscribe for convenience."
  (:require [uix.re-frame :as uix-rf]))

(def use-subscribe
  "React hook that subscribes to a re-frame subscription.
  Delegates to uix.re-frame/use-subscribe (official uix integration).
  Usage: (let [val (use-subscribe [:my-sub])] ...)"
  uix-rf/use-subscribe)
