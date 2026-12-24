# oracle

Node harness running pinned upstream Modelina (+ D19 patches) to produce committed goldens (D10, D17). Case format: header of `run.mjs`. Usage: `CLAUDE.md` § Oracle.

## Case groups

| group | cases | source |
|---|---|---|
| `smoke/` | 1 | harness smoke test |
| `typescript/` | 28 | TS generator options and presets (M2.001–M2.004) on JSON Schema inputs `inputs/jsonschema/` |
| `kotlin/` | 18 | Kotlin generator options, complete models and presets (M4.014–M4.016) on JSON Schema inputs `inputs/jsonschema/` |
| `go/` | 17 | Go generator options, complete models, discriminated unions, presets (M5.007–M5.009) on JSON Schema inputs `inputs/jsonschema/` + inline AsyncAPI |
| `rust/` | 22 | Rust generator options, complete models and `RUST_COMMON_PRESET` (M5.022–M5.023) on JSON Schema inputs `inputs/jsonschema/` (incl. `rust-types.json`) and AsyncAPI 3.0 `inputs/asyncapi/pets-polymorphism.yml` (discriminator) |
| `scala/` | 17 | Scala generator options, complete models and description preset (M5.025–M5.026) on JSON Schema inputs `inputs/jsonschema/` (incl. `scala-types.json`) |
| `java/` | 74 | Java generator options, complete models and presets (M4.008–M4.012): 20 on JSON Schema inputs `inputs/jsonschema/`, 54 `spec-*` from upstream Java specs (2.x documents converted to 3.0.0, D3) |
| `javascript/` | 22 | JavaScript generator options (module system, indentation, processor options), complete models and `JS_COMMON_PRESET` (M5.011–M5.013) on JSON Schema inputs `inputs/jsonschema/` (incl. `javascript-types.json`) and AsyncAPI 3.0 `inputs/asyncapi/pets-polymorphism.yml` |
| `examples/` | 86 | D11 layer 2: upstream `examples/*` (generator, options, built-in presets, input). typescript 31, java 15, csharp 9, kotlin 6, go 5, javascript 5, python 5, php 4, scala 3, dart 2, cplusplus 1. Skipped: `cases/examples/SKIPPED.md` |
| `asyncapi/` | 276 | D11 layer 3: `asyncapi/spec` v3.0.0 examples (18 single-file + 5 `social-media` multi-file via `inputUri`) × 12 generators, default options. Inputs: `inputs/asyncapi/`. Skipped: `cases/asyncapi/SKIPPED.md` |

All generator groups (incl. `cplusplus/`, `csharp/`, `dart/`, `php/`, `python/`) also have `collisions-default` (Q180, `inputs/jsonschema/property-collisions.json`) and `consts-falsy*` (OQ18/Q181, `inputs/jsonschema/falsy-consts.json`).

Notes:
- Patches touching `node_modules/...` (parser-js, schema parsers; e.g. `Q33.patch`) are applied by `build-modelina.sh` after `npm ci`; others to Modelina sources before it.
- Example inputs in AsyncAPI 2.x were converted once to 3.0.0 with `@asyncapi/converter` 2.0.2 (D3); the case `description` says so.
- Multi-call examples get one case per call: `<example>-<variant>.json`.
- `examples/asyncapi-avro-schema`: upstream generates Avro payload models by default; KMP needs the Avro opt-in (D3).
- `FileGenerator.generate` examples (dart/java/python) use the plain generator: same in-memory output.

## Parser validate oracle (`parser/validate.mjs`, D28, C.009)

`npm run parser-validate-goldens [-- <filter>]` (needs `.modelina` and `UPSTREAM_DIR`/`.upstream` for parser-js rule specs): parser-js 3.6.0 `Parser.validate` on `inputs/asyncapi`, `cli/fixtures`, `parser/validate-cases` (`own/` load/ref/structure cases, `mocks/` = copies of parser-js `test/mocks`) and every `document` of parser-js `test/ruleset/rules/**` (embedded in the golden) → `parser/validate-goldens/<case>.json`. Kept: `asyncapi-document-resolved`/`-unresolved`, `asyncapi-is-asyncapi`, non-`asyncapi*` codes (`parser`, `invalid-ref`, ...). ~4 min (Spectral per doc).

## CLI oracle (`cli/`, D31)

Separate npm project: pinned `@asyncapi/cli` 6.3.1 + npm `overrides` = its own lockfile versions (parser 3.6.4, specs 6.11.1, bundler 1.1.1, optimizer 2.0.1, diff 0.6.1, modelina(-cli) 5.10.1). Needs Node ≥ 24.11 (cli `engines`).

- `cd testing/oracle/cli && npm ci && npm run cli-goldens [-- <filter>]` → `cli/goldens/<group>/<name>.json`. `cli/patches/<Qn>.patch` (quirk fixes in pinned deps, e.g. `Q400.patch` for the optimizer `$ref`) are applied by `run.mjs` after `npm ci`; the optimizer pin then reads `2.0.1+Q400`.
- Case format: header of `cli/run.mjs` (`args`, `fixtures`, `env`, `stdin`). Fixtures only from `cli/fixtures/` (copies of `.upstream/cli/test/...`) or `inputs/`; never `.upstream`.
- Each case: fresh temp cwd + isolated HOME/USERPROFILE (real `~` untouched); telemetry off (`CI=true` + `ASYNCAPI_METRICS_CONFIG_PATH` file with `analyticsEnabled: "false"`).
- Golden: `pins`, `args`, `exitCode`, `stdout`, `stderr`, `json` (parsed stdout with `--json`), `files` / `homeFiles` (new or changed files, path → content). Normalized: temp dirs → `<cwd>`/`<home>`/`<tmp>`, harness dir → `<oracle-cli>`, CRLF → LF.

D31 equality per command (consumed from C.002 on, Kotlin tests in-process, no Node):

| command | compared |
|---|---|
| `generate models` | `files` byte-exact |
| `validate` | exit code + (pointer, severity) set; messages free |
| `bundle`, `optimize`, `format`, `pretty` | output document equal as value incl. key order (YAML style free) |
| `diff` | change list exact + exit code |
| all | exit code identical where flags are shared; `--json` envelope keys `{status, message, data, errors}` |
| `config`, `new file` | own tests, no goldens |

| group | cases |
|---|---|
| `generate/` | `models-{typescript,java,python}`: `inputs/asyncapi/streetlights-mqtt.yml` (3.0), `-o out` → 0 models upstream (OQ25); `models-typescript-v2` (2.2.0 doc, 1 file); `models-java-no-package` (exit 21) |
| `validate/` | `valid`, `invalid`, `invalid-json`, `missing-file` |
| `format/` | `yaml-to-json` |
| `pretty/` | `yaml` |
| `bundle/` | `external-ref-v3` (external channel `$ref`) |
| `optimize/` | `unoptimized`, `unoptimized-json` |
| `diff/` | `v3-json`, `v3-no-error` |

`--version` excluded (version string = upstream's, D32).

`cli/fixtures/` = copies of `.upstream/cli` v6.3.1 test files: `bundle/{first-asyncapiv3,channels}.yaml` ← `test/integration/bundle/`; `optimize/unoptimizedSpec.yml` ← `test/fixtures/dummyspec/`; `diff/specification-v3{,-diff}.yml`, `validate/specification-invalid.yml`, `generate/specification-v2.yml` (= `specification.yml`) ← `test/fixtures/`.

Upstream notes: stdout of `generate models` carries clack spinner ANSI codes (kept raw); `generate models` with `-o` on a 3.x doc writes nothing and exits 0 (OQ25); `java`/`python` require `--packageName` (exit 21); `diff` with breaking changes exits 17.

## Markdown oracle (`markdown/`, D39, G.010)

Separate npm project: `@asyncapi/generator` 3.5.2 + `@asyncapi/markdown-template` 2.0.0 (overrides: `@asyncapi/parser` 3.6.0, openapi-sampler 1.3.1). Node ≥ 24.11.

- `cd testing/oracle/markdown && npm ci && npm run markdown-goldens [-- <filter>]` → `markdown/goldens/<case>.md` + `goldens/index.json` (pins; cases `{case, document, params, file}`). `run.mjs` applies `../sampler/patches` and `markdown/patches/<Qn>.patch` (Q373–Q376) to `node_modules`; the pin reads `2.0.0+Q373+Q374+Q375+Q376`.
- Documents: `inputs/asyncapi/*.yml`, `social-media-<service>`, 3.x `cli/fixtures` (`cli-<dir>-<name>`, `validate/` excluded). Variants (`<doc>--<variant>`): `toc-false`, `front-matter` (`frontmatter.yaml`), `front-matter-version`, `out-filename`, `version`. 33 goldens.
- Kotlin: `MarkdownTemplateSetTest` renders each case with the built-in `markdown` set, byte-exact after LF; CLI `TemplateCommandsTest` checks `generate fromTemplate <doc> markdown`.

## sampleOf oracle (`sampler/`, D39, G.009)

Separate npm project: pinned `openapi-sampler` 1.3.1 (= markdown-template 2.0.0 lockfile) + `@asyncapi/parser` 3.6.0 (parse and resolve the corpus). Node 18+.

- `cd testing/oracle/sampler && npm ci && npm run sampler-goldens [-- <filter>]` → `sampler/goldens/<document>.json` (`social-media-<service>` for the multi-file documents). `sampler/patches/<Qn>.patch` (quirk fixes in `node_modules/openapi-sampler`, e.g. `Q371.patch`) are applied by `run.mjs` after `npm ci`; the golden pin then reads `1.3.1+Q371`.
- Input: the D11 corpus `inputs/asyncapi` (19 documents + 5 `social-media` services): schemas of `channels/*/messages/*/{payload,headers}`, `components/messages/*/{payload,headers}`, `components/schemas/*`; a schema object reachable twice is sampled once. Each schema is sampled with 3 option sets: default, `skipNonRequired`, `skipReadOnly`+`skipWriteOnly`.
- Golden: `{openapi-sampler, parser, document, samples: [{pointer, options, sample}]}`. Kotlin (`SamplerGoldensTest`) resolves `pointer` in the KMP-parsed document and compares `sampleOf` as value including key order (numbers by value). No exceptions.
