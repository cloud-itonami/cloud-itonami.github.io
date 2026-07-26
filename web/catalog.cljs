;; In-browser filtering of the fleet catalog -- ClojureScript run by
;; scittle (no build step, no hand-written .js), same pattern as the
;; venture demo pages. Data is the JSON the generator embedded from the
;; kotoba-lang/industry registry.
;;
;; 行は **hiccup で組み html.core が文字列化する** — 生 HTML の文字列連結は
;; しない(生成側 generate.cljs と同じ規約)。html.core が属性値もテキストも
;; エスケープするので自前の esc も要らない。html_core.cljs は generate.cljs が
;; ページと一緒に同梱する。
(ns fleet.catalog)

;; html.core は先に読み込まれている前提で **完全修飾** で呼ぶ。
;; ns の :require にしないのは、headless ハーネス(verify_catalog.cljs)が
;; このファイルを load-string で評価するため — nbb の load-string は ns の
;; :require を解決できない(実測: "Doesn't support name:")。ブラウザ側は
;; html_core.cljs を先に読む script 順で、nbb 側は事前 require で満たす。

(def entries
  (js->clj (js/JSON.parse (.-textContent (js/document.getElementById "catalog-data")))
           :keywordize-keys true))

(defn- link-cell [url label]
  (if url [:a {:href url} label] "—"))

(defn- row [e]
  [:tr
   [:td (:id e)]
   [:td (:name e)]
   [:td (link-cell (:repo e) "repo")]
   [:td (link-cell (:demo e) "demo")]])

(defn- matches? [e q]
  (or (= q "")
      (.includes (.toLowerCase (str (:id e) " " (:name e))) q)))

(defn- render! []
  (let [q (.toLowerCase (.-value (js/document.getElementById "q")))
        hits (filterv #(matches? % q) entries)]
    (set! (.-innerHTML (js/document.getElementById "rows"))
          (html.core/->html (into [:<>] (map row hits))))
    (set! (.-hidden (js/document.getElementById "empty")) (boolean (seq hits)))))

(.addEventListener (js/document.getElementById "q") "input" render!)
(render!)
