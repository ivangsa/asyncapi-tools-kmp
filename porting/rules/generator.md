# Rules: asyncapi-generator (phases G1–G4)

Spec: D34–D40, `porting/cli-port.md` (generation flow). Not compatible with `@asyncapi/generator` (no React engine, npm, hooks, `AsyncAPIDocument`). Model: ZenWave `AbstractAsyncapiGenerator`.

- Package `com.asyncapi.kmp.generator`; depends on parser, modelina, handlebars-kmp, js-interpreter-kmp (G.012 only).
- Built-in `html` set: module `asyncapi-generator-html` (package `com.asyncapi.kmp.generator.html`), registered via `BuiltInTemplateSets.withLazy` + the `HelperLibrary` hook; `asyncapi-generator` stays free of the bundle.
- AsyncAPI 3.x only; 2.x and documents outside the manifest `asyncapi` range rejected with a diagnostic.
- Template input (D35) = resolved map (parser ids) + per-slot context + JSONPath + semantic helpers. AsyncAPI 3 semantics (role × action → producer/consumer, services by tag, operation messages ⊆ channel messages, reply, filters) only in semantic helpers, each tested on the D11 corpus. No typed document layer.
- Template sets (D36) = data: `asyncapi-template.yaml` manifest (typed options, `templates[]` with `slot`, `template`, `target`, `when`, `overwrite`, optional `models` = D29 config) + text files. Slots fixed by D36. No compiled plugins.
- Loaders: built-in resources, dir, zip, https, git; cache `~/.asyncapi/templates/<hash>`. Remote scripts need `--trust-template-scripts` (D38).
- Output deterministic: stable order, LF, no timestamps. File writes through one internal writer (testable, `--no-overwrite`/`--force-write`).
- Built-in sets: `markdown` byte-exact vs markdown-template 2.0.0 goldens; `sampleOf` vs openapi-sampler goldens; `html` smoke only (D39). Upstream bugs in those fixed + logged as quirks with oracle patches.
- Commits: `feat(G.0xx): ...` for engine/features, `port(G.0xx): <upstream name>` for ports (JSONPath, openapi-sampler, markdown-template).

## Script-helper contract (D38, G.012; shared with ZenWave SDK)
Provisional until G.012 lands; any change here = note in the G.012 commit.
- Files: `helpers/*.js` in the set, evaluated once per set in one sandboxed `js-interpreter-kmp` context (no `require`, I/O, timers).
- Registration: every top-level `function` declaration not starting with `_` = helper of the same name; name clash with a built-in helper = load error.
- Call: `name(...params, options)`; `options.hash` = hash args, `options.data.root` = root context; values are live read-only views of the template context (maps/lists/primitives).
- Return: string inserted escaped (`{{ }}`) or raw (`{{{ }}}`); other values → JS `String()`; `undefined`/`null` → empty.
- v1: inline helpers only (no `options.fn`/`options.inverse` block helpers).
