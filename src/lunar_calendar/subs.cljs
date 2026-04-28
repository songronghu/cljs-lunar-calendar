(ns lunar-calendar.subs
  (:require [re-frame.core :as rf]))

(rf/reg-sub
 :current-date
 (fn [db]
   (:current-date db)))

(rf/reg-sub
 :view-date
 (fn [db]
   (:view-date db)))
