# CLI + generator port

Functional spec: `.upstream/cli` (v6.3.1, a7a7cb8), `.upstream/generator` (@asyncapi/generator 3.5.2, 8bbc5ee). See docs/decisions.md D24–D41.

## Scope

### CLI (D24, D25)
Upstream command names, positionals, exit-code ranges and `--json` envelope kept; flags may diverge (table below).

| Command | Phase | Notes |
|---|---|---|
| `generate models <lang> <file>` | C1 | D29 |
| `format`, `pretty` | C1 | |
| `config context add\|edit\|current\|list\|remove\|use\|init`, `config auth add` | C1 | same files as upstream (D30) |
| `config versions`, `config analytics` | C1 | analytics = no-op (D32) |
| `new file` | C1 | |
| `validate` | C2 | structural only (D28) |
| `bundle` | C3 | parser `bundle()` (D33) |
| `optimize`, `diff` | C4 | `asyncapi-tools` (D33); diff = upstream rules |
| `generate fromTemplate`, `new template` | G1 | D40 |
| `convert`, `start studio\|preview\|api`, `studio install`, `generate client` | out | D25 |

### Generator (D34–D39)
- Own SDK-generator framework (ZenWave model), no `@asyncapi/generator` compatibility; AsyncAPI 3.x only.
- Template sets = text (Handlebars) + manifest, loaded at runtime; optional JS script helpers.
- Built-in sets: `markdown` (oracle: markdown-template 2.0.0), `html` (standalone react-component bundle).
- Not ported: java-template, java-spring-cloud-stream-template (scaffolds), baked-in websocket/kafka clients (experimental; Quarkus = scaffolds).

## Architecture

| Module | Content | Depends on |
|---|---|---|
| `js-interpreter-kmp` | JS interpreter, port of karate-v2 `karate-js` (D38) | – |
| `handlebars-kmp` | Handlebars 4.x engine (D37) | – (JS helpers adapter in generator) |
| `asyncapi-parser` (+) | JSONPath (D35), `validate()` (D28), `bundle()` (D33) | JSRP, json-schema-validator-objects |
| `asyncapi-modelina` (+) | declarative config + preset registry (D29) | |
| `asyncapi-tools` | optimize, diff (D33) | parser |
| `asyncapi-generator` | manifest, slot walker, semantic + built-in helpers, `sampleOf`, set loaders, built-in sets | parser, modelina, handlebars-kmp, js-interpreter-kmp |
| `asyncapi-cli` | clikt commands, errors/exit codes, `--json`, I/O, distribution | all of the above |

- groupId `com.asyncapi.kmp`, packages `com.asyncapi.kmp.<module>` (D41). `js-interpreter-kmp`/`handlebars-kmp` stay AsyncAPI-free (extractable).
- All commonMain; platform code only for `main`, file system, HTTP (via JSRP loaders), resources.
- Runtime targets: JVM, Node.js (D23). Distribution: fat jar, GraalVM native-image, npm, Docker, jbang (D26).

### Generation flow (D34–D36)
1. Load set (built-in / dir / zip / https / git, cache) → parse + validate manifest, resolve options.
2. Parse document (parser: dereference, traits, schema formats, parser ids); reject non-3.x or outside manifest `asyncapi` range.
3. Optional `models` → Modelina (D29) into the output.
4. Walk: role × action → producer/consumer, services by tag, filters → slots; per template: `when` → render `target` → render template → write (respect `overwrite`, `--no-overwrite`, `--force-write`).

### Errors (D24)
`ApplicationError(code, exitCode)`; ranges from upstream `src/errors/error-codes.ts`. `--json` → `{status, message, data, errors[{code, message}]}`.

## Flag mapping (upstream → KMP)

| Command | Upstream | KMP |
|---|---|---|
| all | `--json` | same |
| `generate models` | `--tsXxx`, `--javaXxx`, `--csharpXxx`, `--goXxx`, `--pyDantic` | accepted as aliases → preset/option config (D29) |
| `generate models` | – | `--config`, `--preset name[:k=v]`, `--option k=v` |
| `generate models` | `--no-interactive` | accepted, no-op (never interactive) |
| `validate` | `--diagnostics-format` 12 values (5 fall back to stylish) | `stylish\|json`; others = error |
| `validate` | `--score`, `--suppressWarnings`, `--suppressAllWarnings`, `-w` | rejected (no semantic rules) |
| all with input | `--proxyHost/--proxyPort` (main doc only) | same + env proxy; applies to every fetch (D30) |
| all with input | – | `-` = stdin |
| `generate fromTemplate` | `-p`, `-o`, `--force-write`, `-n/--no-overwrite` | same |
| `generate fromTemplate` | `-i/--install`, `--registry-*`, `-d/--disable-hook`, `--map-base-url`, `--debug`, `-w` | rejected with explanation |
| `generate fromTemplate` | – | `--trust-template-scripts`, `--no-cache` |

Complete per-command table: task C.002.

## Oracle (D31)
- `oracle/cli`: pinned `@asyncapi/cli@6.3.1` (+ its bundler/optimizer/diff versions); cases `oracle/cli/cases/*.json` → goldens (exit code, `--json` stdout, file tree).
- Validation: (pointer, severity) sets vs parser-js 3.6.0 (D28).
- Markdown set: goldens from markdown-template 2.0.0 run by `@asyncapi/generator` 3.5.2 (needs Node ≥ 24.11 to regenerate). `sampleOf`: goldens from openapi-sampler.
- Libraries: `js-interpreter-kmp` = pinned test262 subset; `handlebars-kmp` = handlebars.js `spec/` + mustache spec.
- No Node at test time; `./gradlew build` verifies everything.

## Phases (D41)
| Phase | Content | Verified by |
|---|---|---|
| J | `js-interpreter-kmp` | test262 subset |
| H | `handlebars-kmp` | handlebars.js + mustache specs |
| C1 | CLI base, I/O, config, `generate models`, `format`, `pretty`, `new file` | `oracle/cli` |
| C2 | parser `validate()` + `validate` | parser-js pointer sets |
| G1 | generator engine, set loaders, `generate fromTemplate`, `new template` | tests + example SDK set |
| G2 | `sampleOf` + `markdown` set | markdown-template + openapi-sampler goldens |
| G3 | `html` set | smoke |
| G4 | script helpers | tests |
| C3 | parser `bundle()` + `bundle` | bundler oracle |
| C4 | `asyncapi-tools` optimize, diff + commands | optimizer/diff oracle |
| D | distribution + release workflow | smoke per channel |

J ∥ C1. Tasks: `porting/port-manifest.md` (J.xxx, H.xxx, C.xxx, G.xxx, D.xxx). CLI is user-tested only after D.

## Upstream sources to pin (`porting/tools/fetch-upstream.sh`)
cli v6.3.1, generator 3.5.2, karate v2.1.4 (`karate-js`), test262 d5e73fc8 (done); handlebars.js 4.x, mustache spec, markdown-template 2.0.0, html-template 3.5.6, openapi-sampler (pins in their first task).

Versions used by `@asyncapi/cli` 6.3.1 (its `package-lock.json`; C.001), = `oracle/cli` (npm `overrides`):

| Package | Version | Source (`.upstream/`) |
|---|---|---|
| `@asyncapi/bundler` | 1.1.1 | `cli/packages/bundler` (cli monorepo; npm gitHead 4348318 = v6.3.1 sources, only a lodash range differs) |
| `@asyncapi/optimizer` | 2.0.1 | `cli/packages/optimizer` (idem) |
| `@asyncapi/diff` | 0.6.1 | `cli/packages/diff` (idem) |
| `@asyncapi/specs` | 6.11.1 | `spec-json-schemas` @ v6.11.1 (e609fc2); also what parser-js 3.6.x locks (D28) |
| `@asyncapi/parser` | 3.6.4 | not fetched: `parser-js` stays at 3.6.0 (Modelina pin); 3.6.x patch diffs irrelevant until C.010 |
| `@asyncapi/modelina` (via modelina-cli) | 5.10.1 | not fetched: `modelina` f8e205b (v5.10.1+139, D10). `oracle/cli` runs npm 5.10.1 unpatched: goldens touched by Modelina quirks (D19) need an `oracle/cli` patch when C.006 consumes them |
