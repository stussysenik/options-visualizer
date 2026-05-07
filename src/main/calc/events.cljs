(ns calc.events
  (:require [re-frame.core :as rf]
            [calc.db :refer [default-db]]
            [calc.schema :as s]))

(rf/reg-event-db
 :initialize-db
(fn [_ _]
    default-db))

(rf/reg-event-db
 :update-param
 (fn [db [_ key value]]
   (if (js/isNaN value)
     db
     (let [params (assoc (:params db) key value)
           err    (s/validate-params params)]
       (assoc db :params params :error err)))))

(rf/reg-event-db
 :set-opt-type
 (fn [db [_ opt-type]]
   (let [err (s/validate-type opt-type)]
     (assoc db :opt-type opt-type :error err))))

(rf/reg-event-db
 :reset-to-defaults
(fn [_ _]
    default-db))
