(ns lunar-calendar.events
  (:require [re-frame.core :as rf]))

;; 初始状态
(rf/reg-event-db
 :initialize-db
 (fn [_ _]
   (let [today (js/Date.)]
     {:current-date {:year (.getFullYear today) 
                     :month (inc (.getMonth today)) 
                     :day (.getDate today)}
      :view-date    {:year (.getFullYear today) 
                     :month (inc (.getMonth today))}})))

;; 选择特定的一天
(rf/reg-event-db
 :select-day
 (fn [db [_ date]]
   (assoc db :current-date date)))

;; 切换月份
(rf/reg-event-db
 :change-month
 (fn [db [_ delta]]
   (let [{:keys [year month]} (:view-date db)
         new-month (+ month delta)]
     (cond
       (> new-month 12) (assoc db :view-date {:year (inc year) :month 1})
       (< new-month 1)  (assoc db :view-date {:year (dec year) :month 12})
       :else            (assoc-in db [:view-date :month] new-month)))))

;; 下一天的旧逻辑可以保留或重定向
(rf/reg-event-db
 :next-day
 (fn [db _]
   (let [{:keys [year month day]} (:current-date db)
         ;; 使用 JS Date 自动处理溢出
         next-date (js/Date. year (dec month) (inc day))]
     (assoc db :current-date {:year (.getFullYear next-date)
                              :month (inc (.getMonth next-date))
                              :day (.getDate next-date)}))))
