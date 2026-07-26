;; Generates ../index.html -- the cloud-itonami fleet catalog served at
;; https://cloud-itonami.github.io/ (the org's root Pages site, the same
;; host that already serves the per-venture demos under
;; /cloud-itonami-isic-*/). Markup/styling as data via kotoba-lang/html
;; + kotoba-lang/jp-go-digital-design-system (nbb authoring, zero build
;; step for visitors; in-browser filtering is `catalog.cljs` run by
;; scittle) -- the same pattern as the venture demo pages.
;;
;; UI は デジタル庁デザインシステム(DADS)を kotoba-lang/jp-go-digital-design-system
;; 経由で使う。cloud-itonami は行政・公共制度をソフトウェアとして実装する事業群
;; (職業安定法5条の4 の実装、法域別の差別禁止判定など)なので、モノレポ標準の
;; kotoba-ui ではなく DADS を明示的に選択している(ADR-2607261600 — jp-go-dds
;; README の「採用する repo は理由を ADR に書く」規約に対応)。DADS は light mode
;; 固定(上流に dark palette が無い)なので、移行前の prefers-color-scheme による
;; dark 対応はこの移行で意図的に落としている。
;;
;; The catalog is NOT hand-typed: it is generated from
;; kotoba-lang/industry's registry.edn -- the fleet's machine-readable
;; source of truth for maturity, repos and demo links -- so this page
;; can never drift from the registry (see docs/adr/0001).
;;
;; Run (from this web/ directory, inside the monorepo checkout;
;; standalone forks clone kotoba-lang/{industry,html,css,jp-go-digital-design-system}
;; as siblings, same layout as the venture quickstarts):
;;   ../../../../node_modules/.bin/nbb \
;;     --classpath "../../../kotoba-lang/html/src:../../../kotoba-lang/css/src:../../../kotoba-lang/jp-go-digital-design-system/src" \
;;     generate.cljs [path-to-registry.edn]
(require '[clojure.edn :as edn]
         '[css.core :as css]
         '[html.core]
         '[jp-go-dds.core :as dds]
         '[jp-go-dds.page :as page]
         '["fs" :as fs])

(def registry-path
  (or (first *command-line-args*)
      "../../../kotoba-lang/industry/resources/kotoba/industry/registry.edn"))

;; vendored DADS CSS。jp-go-dds.page は I/O を持たない純関数を保つ設計なので
;; 呼び出し側(ここ)が読んで :css で渡す。既定は monorepo / sibling-fork の
;; レイアウト。別レイアウト(CI、worktree 等)からは JP_GO_DDS_CSS で上書きする。
(def dds-css-path
  (or (some-> js/process.env.JP_GO_DDS_CSS not-empty)
      "../../../kotoba-lang/jp-go-digital-design-system/resources/jp_go_dds/dds.css"))
(def dds-css (fs/readFileSync dds-css-path "utf8"))

(def registry (edn/read-string (fs/readFileSync registry-path "utf8")))
(def industries (:industries registry))
(def implemented (vec (filter #(= :implemented (:maturity %)) industries)))
(def n-implemented (count implemented))
(def n-blueprint (count (filter #(= :blueprint (:maturity %)) industries)))
(def n-total (count industries))
;; :spec = everything not yet at blueprint/implemented tier (matches
;; kotoba.industry/maturity-of's default-to-:spec semantics closely
;; enough for an honest headline count).
(def n-spec (- n-total n-implemented n-blueprint))

(defn entry->json [e]
  {:id (:id e) :name (:name e)
   :repo (:repo e)
   :demo (:demo e)})

(def demo-urls (vec (keep :demo industries)))

;; ページ固有の微調整のみ。**CSS は EDN で書く**(生 CSS 記法を持ち込まない) —
;; kotoba-lang/css が `[selector decls]` のベクタ列を CSS 文字列にする。map では
;; なくベクタ列にしているのは順序のため(Clojure の map は要素数が閾値を超えると
;; ハッシュ順になり、CSS のカスケード=後勝ちが壊れる)。
;; 色・字送りは DADS token を参照し raw hex は書かない(kotoba-uiux 規約)。
;; レイアウトの土台は dds-ext-*(jp-go-dds.core/ext-rules)。
(def app-rules
  [[".fleet-header" {:padding-block "2.5rem 0"}]
   [".fleet-header .dads-heading" {:margin "0 0 .5rem"}]
   [".fleet-lead" {:color "var(--color-neutral-solid-gray-700)"
                   :line-height 1.7 :margin ".75rem 0 0"}]
   [".dds-ext-section>.dds-ext-stack" {:margin-top "1.5rem"}]
   [".fleet-card .dads-heading" {:margin "0 0 .5rem"}]
   [".fleet-card p" {:margin 0 :color "var(--color-neutral-solid-gray-700)"
                     :line-height 1.7}]
   [".fleet-search" {:max-width "32rem" :margin-bottom "1.5rem"}]
   ;; DADS の input 自体は幅指定を持たない(ブラウザ既定の size に従う)ので
   ;; field 幅いっぱいに広げる。放置すると placeholder が途中で切れる。
   [".fleet-search .dads-input-text__input" {:width "100%"}]
   [".fleet-empty" {:color "var(--color-neutral-solid-gray-600)" :margin-top "1rem"}]
   [".fleet-steps" {:line-height 1.9 :padding-left "1.25rem" :margin 0}]
   [".fleet-steps li" {:margin-block ".35rem"}]
   [".fleet-footer" {:border-top "1px solid var(--color-neutral-solid-gray-200)"
                     :margin-top "3rem" :padding-block "1.5rem 3rem"
                     :color "var(--color-neutral-solid-gray-600)"
                     :font-size ".875rem" :line-height 1.8}]
   [".fleet-footer p" {:margin 0}]
   ["code" {:font-family "var(--font-family-mono)"
            :background "var(--color-neutral-solid-gray-50)"
            :border "1px solid var(--color-neutral-solid-gray-200)"
            :border-radius 4 :padding "1px 5px" :font-size ".9em"}]])

(def app-css (css/css {:rules app-rules}))

(defn wedge-card [{:keys [href title lead body]}]
  (dds/card
   [:div {:class "fleet-card"}
    [:h3 {:class "dads-heading" :data-size "20"}
     [:a {:href href} title] " — " lead]
    [:p body]]))

;; Library テーブルの行は scittle(catalog.cljs)が実行時に流し込むので、静的行を
;; 組む dds/table ではなく DADS の table markup を直接組んで tbody に id を付ける。
;; DADS のセル装飾は `.dads-table__table :is(td, th)` という子孫セレクタなので、
;; 注入された素の <tr><td> にもそのまま効く(装飾のために catalog.cljs 側へ
;; class を足す必要は無い)。
(def library-table
  [:div {:class "dads-table" :data-row-stripe true}
   [:table {:class "dads-table__table"}
    [:thead
     (into [:tr]
           (map (fn [h] [:th {:class "dads-table__col-header" :scope "col"} h])
                ["ISIC" "name" "repo" "demo"]))]
    [:tbody {:id "rows"}]]])

(def body
  (dds/container
   [:header {:class "fleet-header"}
    (dds/heading 1 [:span "cloud-itonami fleet "
                    (dds/chip-label (str n-implemented " implemented")
                                    {:color "blue" :style "filled-1"})])
    [:p {:class "fleet-lead"}
     "業種(ISIC)ごとの governed OSS ビジネス実装カタログ。この一覧は "
     [:a {:href "https://github.com/kotoba-lang/industry"} "kotoba-lang/industry"]
     " のレジストリ(機械可読の SSoT、全 " n-total " 業種)から生成されています — 手書きではありません。"
     "各実装は同一アーキテクチャ: LLM advisor は提案のみ・独立ガバナー(HARD check は人間でも覆せない)・"
     "実世界の行為は常時人間承認・追記専用監査台帳。AGPL-3.0 で fork して自分の事業として運営できます。"]
    [:p {:class "fleet-lead"}
     "成熟度の内訳(正直な現在地): implemented " n-implemented
     " · blueprint " n-blueprint " · spec " n-spec " / 全 " n-total " 業種。"]]

   (dds/section
    {:title "Sales wedge — 購入・運用支援する旗艦業種"}
    [:p {:class "fleet-lead"}
     "cloud-itonami が直接販売・運用支援するのは下記の旗艦業種"
     "（求人アグリゲーター型 / HR SaaS 型 / 地域雇用・人材紹介型）です。"
     "狭い楔(wedge)としてここに集中し、残りの実装は下記 "
     [:strong "Library"] "（fork 自由・直接販売対象外）として公開します。"]
    (apply dds/stack
           (map wedge-card
                [{:href "/cloud-itonami-isic-6399/"
                  :title "Meta Job Search"
                  :lead "求人アグリゲーターの置き換え"
                  :body (str "Indeed・LinkedIn Jobs・Glassdoor・ZipRecruiter・Monster・求人ボックス・Seek・Naukri 等、"
                             "世界各地の求人アグリゲーターが抱える課題を置き換える。"
                             "掲載拒否理由(募集終了・賃金不一致・転載許諾・差別広告)を実判定つきで公開。"
                             "訂正・取下げは番号つき記録。職業安定法5条の4 をソフトウェアとして実装。6 法域対応。")}
                 {:href "/cloud-itonami-isic-6310/"
                  :title "Talent Board"
                  :lead "HR SaaS の置き換え"
                  :body (str "Workday・SAP SuccessFactors・BambooHR・Personio・Rippling・HiBob・カオナビ 等、"
                             "世界各地の HR/人事情報システムが抱える課題を置き換える。"
                             "保護属性は評価・配置転換の根拠にできず、帳票は目的に許された列のみ。"
                             "人材データは自分の Store に残る。配置転換は常時人間承認 + from/to/承認者の台帳化。")}
                 {:href "/cloud-itonami-isic-7810/"
                  :title "Placement Desk"
                  :lead "地域雇用・人材紹介エージェンシーの置き換え"
                  :body (str "Randstad・Adecco・ManpowerGroup・Robert Half・Bullhorn 等、"
                             "世界各地の人材紹介エージェンシー/ATS が抱える課題を置き換える。"
                             "候補者 intake・マッチング・紹介手数料の完全性(手数料 = 記録された年俸 × 料率)を実判定。"
                             "配置・手数料確定は常時人間承認 + from/to/承認者の台帳化。法域別の差別禁止・就労資格アセスメント。")}])))

   (dds/section
    {:title (str "Library — 全 actor 実装（fork 自由・直接販売対象外）· "
                 n-implemented " implemented")}
    [:div {:class "fleet-search"}
     (dds/form-field
      {:label "絞り込み" :for "q"
       :support "ISIC コード・業種名で絞り込めます。"
       :support-id "q-support"}
      (dds/input-text {:id "q" :type "search" :autocomplete "off"
                       :aria-describedby "q-support"
                       :placeholder "ISIC コード・名前で絞り込み…"}))]
    library-table
    [:p {:id "empty" :class "fleet-empty" :hidden true} "該当する actor はありません。"])

   (dds/section
    {:title "operator になるには"}
    [:ol {:class "fleet-steps"}
     [:li "vertical を選び、デモとテストスイートを動かす"]
     [:li "その repo の " [:code "docs/operator-quickstart.md"] " に従って fork → 自分のデータ → 自分のデプロイ"]
     [:li "価格の形・認証ラダー(itonami.cloud) は " [:code "docs/business-model.md"] " に — 旗艦3業種は手書きの domain-deep 版、他の actor は registry+blueprint からの生成 baseline（ユニットエコノミクスは illustrative・計測値ではない）"]
     [:li "認証・managed 提供・導入支援に関心があれば、各 repo の "
      [:strong "operator-interest issue"] " から連絡(例: "
      [:a {:href "https://github.com/cloud-itonami/cloud-itonami-isic-6399/issues/new?template=operator-interest.yml"} "Meta Job Search"]
      " / "
      [:a {:href "https://github.com/cloud-itonami/cloud-itonami-isic-6310/issues/new?template=operator-interest.yml"} "Talent Board"]
      " / "
      [:a {:href "https://github.com/cloud-itonami/cloud-itonami-isic-7810/issues/new?template=operator-interest.yml"} "Placement Desk"]
      ")"]])

   [:footer {:class "fleet-footer"}
    [:p "このページは " [:code "web/generate.cljs"] " (nbb) が registry から生成し、絞り込みは "
     [:code "catalog.cljs"] " (scittle = ブラウザ内 ClojureScript) が実行しています。 "
     [:a {:href "https://github.com/cloud-itonami/cloud-itonami.github.io"} "source"]
     " · "
     [:a {:href "https://github.com/cloud-itonami"} "GitHub org"]]]))

;; script は html.core の raw-text tag。子は素の文字列で渡す(jp-go-dds.page 参照)。
(def scripts
  [[:script {:type "application/json" :id "catalog-data"}
    (js/JSON.stringify (clj->js (mapv entry->json implemented)))]
   [:script {:src "https://cdn.jsdelivr.net/npm/scittle@0.6.22/dist/scittle.js"}]
   ;; catalog.cljs は hiccup を html.core で文字列化する(生 HTML を書かない)ので、
   ;; そのライブラリもブラウザへ同梱する。読み込み順は依存順。
   [:script {:type "application/x-scittle" :src "html_core.cljs"}]
   [:script {:type "application/x-scittle" :src "catalog.cljs"}]])

(fs/writeFileSync "../index.html"
                  (str (page/->page
                        {:title "cloud-itonami — governed OSS business fleet catalog"
                         :description "業種ごとの governed OSS ビジネス実装カタログ。LLM advisor は提案のみ、独立ガバナーが検閲、全操作が監査台帳に残る。AGPL で fork 可。"
                         :lang "ja"
                         :css dds-css
                         :app-css app-css}
                        body
                        scripts)
                       "\n"))
(fs/copyFileSync "catalog.cljs" "../catalog.cljs")
;; ブラウザ側 .cljs はコピーするだけ(ビルド無し)。
(def html-root
  (or (some-> js/process.env.KOTOBA_HTML_ROOT not-empty) "../../../kotoba-lang/html"))
(fs/copyFileSync (str html-root "/src/html/core.cljc") "../html_core.cljs")

;; sitemap.xml / robots.txt -- generated from the same registry.edn :demo links
;; the catalog table renders (never hand-typed, can't drift from the registry).
;; Every registry entry with a :demo (the flagship landings above plus the wider
;; fleet's operator-console samples) is listed here, so sitemap discovery tracks
;; the registry automatically as more verticals earn one.
(def sitemap-urls (into ["https://cloud-itonami.github.io/"] demo-urls))

;; sitemap も **EDN/hiccup で組み html.core が文字列化する**(markup を文字列で
;; 手書きしない)。XML 宣言だけは要素ではなく processing instruction なので
;; 文字列のまま前置する。
(def sitemap-doc
  (into [:urlset {:xmlns "http://www.sitemaps.org/schemas/sitemap/0.9"}]
        (map (fn [u] [:url [:loc u]]) sitemap-urls)))
(fs/writeFileSync "../sitemap.xml"
                   (str "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n"
                        (html.core/->html sitemap-doc)
                        "\n"))
(fs/writeFileSync "../robots.txt"
                   (str "User-agent: *\nAllow: /\nSitemap: https://cloud-itonami.github.io/sitemap.xml\n"))

(println (str "wrote index.html (" n-implemented " implemented / " n-total " industries), "
              "sitemap.xml (" (count sitemap-urls) " urls), robots.txt"))
