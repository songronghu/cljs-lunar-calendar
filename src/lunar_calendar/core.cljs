(ns lunar-calendar.core
  (:require
   [reagent.core :as r]
   [re-frame.core :as rf]
   [lunar-calendar.events]
   [lunar-calendar.subs]
   ["react-native" :as rn]
   ["lunar-javascript" :refer [Solar Lunar]]))

;; --- 辅助逻辑 ---

;; 使用 memoize 缓存农历计算结果，解决月份切换时的性能瓶颈
(def get-lunar-info
  (memoize
   (fn [year month day]
     (let [solar (.fromYmd Solar year month day)
           lunar (.getLunar solar)]
       {:lunar-month (.getMonthInChinese lunar)
        :lunar-day   (.getDayInChinese lunar)
        :festivals   (into [] (.getFestivals lunar))
        :jieqi       (.getJieQi lunar)}))))

(defn get-month-days [year month]
  (let [first-day (js/Date. year (dec month) 1)
        start-weekday (.getDay first-day)
        days-in-month (.getDate (js/Date. year month 0))
        padding (repeat start-weekday nil)
        days (map (fn [d] {:year year :month month :day d}) (range 1 (inc days-in-month)))]
    (concat padding days)))

;; --- UI 组件 ---

(defn day-cell [date selected?]
  (let [{:keys [year month day]} date
        lunar (when date (get-lunar-info year month day))
        is-holiday? (and lunar (seq (:festivals lunar)))]
    [:> rn/TouchableOpacity
     {:on-press (when date #(rf/dispatch [:select-day date]))
      :style {:width "14.28%"
              :aspect-ratio 1
              :align-items "center"
              :justify-content "center"
              :border-radius 8
              :background-color (if selected? "#d32f2f" "transparent")}}
     (if date
       [:<>
        [:> rn/Text {:style {:font-size 16 
                             :font-weight (if selected? "bold" "normal")
                             :color (if selected? "white" (if is-holiday? "#d32f2f" "#333"))}} 
         day]
        [:> rn/Text {:style {:font-size 9 
                             :color (if selected? "#ffcdd2" (if is-holiday? "#d32f2f" "#999"))}} 
         (or (first (:festivals lunar)) (:lunar-day lunar))]]
       nil)]))

(defn month-grid []
  (let [{:keys [year month]} @(rf/subscribe [:view-date])
        selected-date @(rf/subscribe [:current-date])
        days (get-month-days year month)
        weekdays ["日" "一" "二" "三" "四" "五" "六"]]
    [:> rn/View {:style {:width "100%" :padding 10 :background-color "white" :border-radius 15 :elevation 3}}
     ;; 月份切换头部：增加内边距以扩大点击区域，按钮改为文字
     [:> rn/View {:style {:flex-direction "row" :justify-content "space-between" :align-items "center" :margin-bottom 15}}
      [:> rn/TouchableOpacity {:on-press #(rf/dispatch [:change-month -1])
                               :style {:padding 15}} ; 扩大点击区域
       [:> rn/Text {:style {:font-size 16 :color "#1976d2" :font-weight "500"}} "上一月"]]
      
      [:> rn/Text {:style {:font-size 20 :font-weight "bold" :color "#333"}} (str year "年 " month "月")]
      
      [:> rn/TouchableOpacity {:on-press #(rf/dispatch [:change-month 1])
                               :style {:padding 15}} ; 扩大点击区域
       [:> rn/Text {:style {:font-size 16 :color "#1976d2" :font-weight "500"}} "下一月"]]]
     
     ;; 星期表头
     [:> rn/View {:style {:flex-direction "row" :margin-bottom 10}}
      (for [wd weekdays]
        ^{:key wd}
        [:> rn/View {:style {:flex 1 :align-items "center"}}
         [:> rn/Text {:style {:color "#999" :font-size 12}} wd]])]
     
     ;; 日期网格
     [:> rn/View {:style {:flex-direction "row" :flex-wrap "wrap"}}
      (for [[idx date] (map-indexed vector days)]
        ^{:key (str year "-" month "-" idx)}
        [day-cell date (= date selected-date)])]]))

(defn date-detail []
  (let [current-date @(rf/subscribe [:current-date])
        lunar-info (get-lunar-info (:year current-date) (:month current-date) (:day current-date))]
    [:> rn/View {:style {:margin-top 20 :padding 20 :align-items "center"}}
     [:> rn/Text {:style {:font-size 18 :color "#666"}} 
      (str (:year current-date) "年" (:month current-date) "月" (:day current-date) "日")]
     [:> rn/Text {:style {:font-size 26 :font-weight "bold" :color "#d32f2f" :margin-vertical 10}}
      (str "农历 " (:lunar-month lunar-info) "月" (:lunar-day lunar-info))]
     (when (seq (:jieqi lunar-info))
       [:> rn/Text {:style {:font-size 18 :color "#2e7d32" :margin-bottom 5}} (str "节气: " (:jieqi lunar-info))])
     (when (seq (:festivals lunar-info))
       [:> rn/View {:style {:background-color "#fff9c4" :padding 10 :border-radius 8 :border-width 1 :border-color "#fbc02d"}}
        [:> rn/Text {:style {:font-size 18 :color "#f57f17" :font-weight "bold"}}
         (clojure.string/join " | " (:festivals lunar-info))]])]))

(defn calendar-view []
  (let [android? (= (.-OS rn/Platform) "android")
        ;; 为 Android 增加顶部状态栏高度的偏移
        status-bar-height (if android? (.-currentHeight rn/StatusBar) 0)]
    [:> rn/SafeAreaView {:style {:flex 1 :background-color "#f5f5f5" :padding-top status-bar-height}}
     [:> rn/ScrollView {:content-container-style {:padding 15}}
      [month-grid]
      [date-detail]]]))

(defn app-root []
  [calendar-view])

;; --- 初始化 ---
(defn ^:export init []
  (rf/dispatch-sync [:initialize-db])
  (let [root (r/reactify-component app-root)]
    ;; 挂载到全局变量供 App.js Web 端使用
    (set! (.-LunarCalendarApp js/globalThis) root)
    ;; 注册原生组件
    (.registerComponent rn/AppRegistry "main" (fn [] root))))
