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
