# cloud-itonami.github.io — the fleet catalog

The org's root Pages site: <https://cloud-itonami.github.io/> — a
static catalog of every implemented governed-actor business, generated
from [`kotoba-lang/industry`](https://github.com/kotoba-lang/industry)'s
registry (the fleet's machine-readable source of truth), so the page
can never drift from the registry. Same zero-build pattern as the
venture demo pages: nbb authoring (`web/generate.cljs`), scittle
in-browser filtering (`web/catalog.cljs`), headless harness
(`web/verify_catalog.cljs`).

```bash
cd web && ../../../../node_modules/.bin/nbb \
  --classpath "../../../kotoba-lang/html/src:../../../kotoba-lang/css/src:../../../kotoba-lang/jp-go-digital-design-system/src" \
  generate.cljs            # regenerate index.html from the registry
../../../../node_modules/.bin/nbb verify_catalog.cljs
```

Standalone forks clone `kotoba-lang/{industry,html,css,jp-go-digital-design-system}`
as siblings (the same layout every venture quickstart uses). Regenerate
whenever the registry advances. See `docs/adr/0001-catalog-surface.md`.

## UI — デジタル庁デザインシステム(DADS)

このページの UI は [`kotoba-lang/jp-go-digital-design-system`](https://github.com/kotoba-lang/jp-go-digital-design-system)
（デジタル庁デザインシステムの cljc hiccup 実装）を使っています。モノレポ標準の
`kotoba-ui` ではなく DADS を選んでいるのは、cloud-itonami が行政・公共制度を
ソフトウェアとして実装する事業群（職業安定法5条の4 の実装、法域別の差別禁止判定
など）であり、日本の公的サービスの視覚言語に揃えることが利用者の信頼判断に
直接効くためです（superproject ADR-2607261600）。

DADS は **light mode 固定**です（上流デジタル庁に dark palette が無い）。
移行前の `prefers-color-scheme` による dark 対応は意図的に落としています。

`web/generate.cljs` は vendored な `dds.css` を相対パスで読みます。別の
ディレクトリレイアウトから動かす場合は環境変数 `JP_GO_DDS_CSS` で
上書きしてください。
