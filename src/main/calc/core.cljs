(ns calc.core
  (:require [calc.db]
            [calc.events]
            [calc.subs]
            [calc.views :as views]
            [re-frame.core :as rf]
            [uix.dom :as dom]))

(defonce root
  (dom/create-root (.getElementById js/document "app")))

(defn mount-root []
  (dom/render-root (views/app) root))

(defn init []
  (rf/dispatch-sync [:initialize-db])
  (mount-root))

(defn ^:export main []
  (init))
