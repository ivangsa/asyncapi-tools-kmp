# Skipped AsyncAPI corpus documents (D11 layer 3)

Corpus = `asyncapi/spec` v3.0.0 `examples/` (fetched into `.upstream/spec`), copied LF-normalized into `oracle/inputs/asyncapi/`, × 12 generators, default options.

| document | reason |
|---|---|
| spec `examples/adeo-kafka-request-reply-asyncapi.yml` | not an upstream crash: parser-js rejects it (remote `$ref`s to `deploy-preview-921--asyncapi-website.netlify.app/.../*.avsc` are dead, 404; kafka binding `key` invalid as a result). Remote refs would also make goldens network-dependent. |
| parser-js `@asyncapi/parser@3.6.0` test fixtures | no AsyncAPI 3.x documents (all 2.x or fragments). |
| ZenWave references (`arcadia-editions/.../zenwave-architecture.yml`, `zenwave/zenwave-playground`) | external repos, out of scope for this corpus. |
| cli fixtures, 2.x docs converted with `@asyncapi/converter` | not done yet. |
