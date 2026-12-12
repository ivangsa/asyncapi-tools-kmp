# Rules: asyncapi-generator (phases G1–G4)

Spec: D34–D40, `porting/cli-port.md` (generation flow). Not compatible with `@asyncapi/generator` (no React engine, npm, hooks, `AsyncAPIDocument`). Model: ZenWave `AbstractAsyncapiGenerator`.

- Package `com.asyncapi.kmp.generator`; depends on parser, modelina, handlebars-kmp, external `io.zenwave360.js:js-interpreter-kmp` (D42; G.012 script helpers only, `implementation`).
- Built-in `html` set: module `asyncapi-generator-html` (package `com.asyncapi.kmp.generator.html`), registered via `BuiltInTemplateSets.withLazy` + the `HelperLibrary` hook; `asyncapi-generator` stays free of the bundle.
- AsyncAPI 3.x only; 2.x and documents outside the manifest `asyncapi` range rejected with a diagnostic.
- Template input (D35) = resolved map (parser ids) + per-slot context + JSONPath + semantic helpers. AsyncAPI 3 semantics (role × action → producer/consumer, services by tag, operation messages ⊆ channel messages, reply, filters) only in semantic helpers, each tested on the D11 corpus. No typed document layer.
- Template sets (D36) = data: `asyncapi-template.yaml` manifest (typed options, `templates[]` with `slot`, `template`, `target`, `when`, `overwrite`, optional `models` = D29 config, optional `handlebars` compile options `compat`/`ignoreStandalone`/`preventIndent`, all off by default = handlebars.js; on = closer to handlebars.java, for ported templates; apply to templates, partials, `target`, `when`, `models` expressions) + text files. Slots fixed by D36. No compiled plugins.
- Loaders: built-in resources, dir, zip, https, git; cache `~/.asyncapi/templates/<hash>`. Remote scripts need `--trust-template-scripts` (D38).
- Output deterministic: stable order, LF, no timestamps. File writes through one internal writer (testable, `--no-overwrite`/`--force-write`).
- Built-in sets: `markdown` byte-exact vs markdown-template 2.0.0 goldens; `sampleOf` vs openapi-sampler goldens; `html` smoke only (D39). Upstream bugs in those fixed + logged as quirks with oracle patches.
- Commits: `feat(G.0xx): ...` for engine/features, `port(G.0xx): <upstream name>` for ports (JSONPath, openapi-sampler, markdown-template).

## Script-helper contract (D38, G.012; shared with ZenWave SDK)
Final (G.012). Engine: `io.zenwave360.js:js-interpreter-kmp` (D42), `JsEngine.callHelper`; same rules as its `docs/host-contract.md`.
- Files: `helpers/*.js` (not subdirectories) in the set, evaluated once per run, in path order, in one sandboxed `js-interpreter-kmp` context (no `require`, I/O, timers, `console`). Eval error (syntax, throw, budget) = `TEMPLATE_SCRIPT_FAILED` (source = script path).
- Registration: every top-level `function` declaration not starting with `_` = helper of the same name (`_name` = private, callable from other scripts); name clash with a built-in helper (`TemplateGenerator.builtInHelperNames` or Handlebars core `each`/`if`/`unless`/`with`/`log`/`lookup`/`helperMissing`/`blockHelperMissing`) = `TEMPLATE_SCRIPT_HELPER_CLASH`, nothing rendered.
- Call: `name(...params, options)`; `options.hash` = hash args, `options.data.root` = root context, `options.name` = helper name; `this` not passed. Values are live read-only views of the template context (maps/lists/primitives; lazy, by identity, never copied: cyclic documents OK; writes throw `TypeError`). A missing path = `null`.
- Return: string inserted escaped (`{{ }}`) or raw (`{{{ }}}`); boolean/number kept as values (so `{{#if (fn)}}` works; rendered like JS `String()`); array / plain object (prototype `Object.prototype` or `null`, `toString` not overridden) kept as a list / map template value (additive change: usable as subexpression, in `#each`/`#with`/`lookup`; a view passed in comes back as the same host object; rendered like JS `String()`: `a,b`, `[object Object]`); other values (`Date`, `Map`, `Set`, functions, objects with own `toString`) → JS `String()`; `undefined`/`null` → empty.
- Limits: 10,000,000 steps (loop iterations + calls) and 10 s wall clock per eval and per helper call; deep recursion = `RangeError`. A failing call = `TEMPLATE_RENDER_FAILED`.
- Trust: scripts of remote sets (https, git) run only with `--trust-template-scripts` (`LoadOptions.trustTemplateScripts`); otherwise the run fails with `TEMPLATE_SCRIPTS_UNTRUSTED` (CLI exit 21). Local, zip and built-in sets are trusted.
- v1: inline helpers only (block use `{{#name}}` = render error; no `options.fn`/`options.inverse`).
