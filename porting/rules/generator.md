# Rules: asyncapi-generator (phases G1–G4)

Spec: D34–D40, `porting/cli-port.md` (generation flow). Not compatible with `@asyncapi/generator` (no React engine, npm, hooks, `AsyncAPIDocument`). Model: ZenWave `AbstractAsyncapiGenerator`.

- Package `com.asyncapi.kmp.generator`; depends on parser, modelina, handlebars-kmp, js-interpreter-kmp (G.012 only).
- AsyncAPI 3.x only; 2.x and documents outside the manifest `asyncapi` range rejected with a diagnostic.
- Template input (D35) = resolved map (parser ids) + per-slot context + JSONPath + semantic helpers. AsyncAPI 3 semantics (role × action → producer/consumer, services by tag, operation messages ⊆ channel messages, reply, filters) only in semantic helpers, each tested on the D11 corpus. No typed document layer.
- Template sets (D36) = data: `asyncapi-template.yaml` manifest (typed options, `templates[]` with `slot`, `template`, `target`, `when`, `overwrite`, optional `models` = D29 config) + text files. Slots fixed by D36. No compiled plugins.
- Loaders: built-in resources, dir, zip, https, git; cache `~/.asyncapi/templates/<hash>`. Remote scripts need `--trust-template-scripts` (D38).
- Output deterministic: stable order, LF, no timestamps. File writes through one internal writer (testable, `--no-overwrite`/`--force-write`).
- Built-in sets: `markdown` byte-exact vs markdown-template 2.0.0 goldens; `sampleOf` vs openapi-sampler goldens; `html` smoke only (D39). Upstream bugs in those fixed + logged as quirks with oracle patches.
- Commits: `feat(G.0xx): ...` for engine/features, `port(G.0xx): <upstream name>` for ports (JSONPath, openapi-sampler, markdown-template).
