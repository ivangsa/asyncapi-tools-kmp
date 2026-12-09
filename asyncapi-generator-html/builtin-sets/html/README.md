# `html` built-in template set (G.011, D39)

`index.html` + vendored `@asyncapi/react-component` standalone bundle (see NOTICE). Rendered client-side; the document
is embedded as JSON in `<script id="asyncapi-document" type="application/json">`, the component config in
`<script id="asyncapi-config">`. `js/app.js` reads both and calls `AsyncApiStandalone.render`.

Params: html-template 3.5.6 names (`baseHref`, `singleFile`, `outFilename`, `favicon`, `config`, `version`,
`sidebarOrganization`). Differences: no `pdf`/`pdfTimeout`, no server-side rendering (empty `#root`), `favicon` is
an href (not fetched or inlined unless default), `config` is JSON text only (no file path), `sidebarOrganization`
is an enum. Helpers: `EmbedHelpers` (`HtmlTemplateSet.HELPERS`).

Embedded into module `asyncapi-generator-html` by the Gradle task `generateBuiltInHtmlSet` (`build.gradle.kts`).
