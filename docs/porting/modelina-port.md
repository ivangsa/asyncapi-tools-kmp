# Modelina KMP port

Functional spec: `.upstream/modelina` (v5.10.1, HEAD f8e205b). See docs/decisions.md.

## Scope
- AsyncAPI-oriented, not a generic Modelina (D3).
- Interpreter ported faithfully (D1).
- Input processors = semantic adapters over a loaded map (loading JSON/YAML and `$ref` resolution happen outside Modelina).
  - In: JSON Schema draft 4/6/7, AsyncAPI 3.x, OpenAPI 3, Swagger 2, Avro (opt-in).
  - Out: XSD, TypeScript, AsyncAPI 2.x.

## Architecture
- Single module `asyncapi-modelina` (D7); packages `input`, `interpreter`, `metamodel`, `split`, `constrain`, `render`, `generators.<lang>` (all 12 output languages, D6). Layer boundaries via packages + `internal`.
- Depends on json-schema-ref-parser-kmp behind internal `SchemaDereferencer` (JSON Schema `$ref` only, D5). No dependency on asyncapi-parser; CLI wires parser → Modelina.
- Synchronous pipeline and presets (D8).
- Runtime targets: JVM, Node.js; later native (.NET, Python) (D6).

## API (D8, D9)
- Sync everywhere except JSON Schema-with-`$ref` entry (suspend / blocking Java / Promise JS).
- Kotlin: data-class options, preset interfaces with `fun interface` hooks, `List<OutputModel>`.
- Java: same + `@JvmOverloads`/builders.
- JS: plain-object facade mirroring upstream `@asyncapi/modelina` shapes.
- Native (later): JSON in/out, built-in presets by name only.

## Oracle (D10)
- `testing/oracle/` Node harness pinned to Modelina 5.10.1 / `f8e205b`; cases → committed golden files.
- Kotlin tests compare against goldens; no Node at test time.
- Exact text; normalize only LF + final newline. Compare model names/order and dependencies too.
- AsyncAPI cases end-to-end through KMP parser (`assignParserIds`, `convertSchemaFormats`).

## Phases (D16)
| Phase | Content | Verified by |
|---|---|---|
| 0 Infra | package skeleton, `IdentityMap`/`IdentitySet`, `jscompat` (D15), `.snap` reader, `testing/oracle/` harness + golden format, exclusion list | jscompat tests vs Node-generated values |
| 1 Core | CommonModel/MetaModel/ConstrainedMetaModel/InputMetaModel, interpreter, JSON Schema processor + `SchemaDereferencer`, CommonModel→MetaModel, Splitter, constraint/type helpers, AbstractGenerator/Renderer/presets | 1:1 specs `test/interpreter`, `test/helpers`, `test/models`, `test/processors/JsonSchema*` |
| 2 TypeScript | generator, renderers, constrainer, presets | specs + snapshots `test/generators/typescript` + TS examples |
| 3 Parser + inputs | parser `assignParserIds()` (D2), `convertSchemaFormats()` (D4), cycle-safe JS `convertToPlain`; AsyncAPI, OpenAPI, Swagger, Avro processors | processor specs + AsyncAPI corpus end-to-end |
| 4 Java, C#, Kotlin | one agent per language, parallel | specs + snapshots + corpus |
| 5 Remaining | Python, Go, Rust, Scala, PHP, C++, Dart, JavaScript | same |
| 6 APIs | JS facade (D9), Java API, `generateToFiles` (expect/actual), publishing; CLI → `docs/porting/cli-port.md` | jvmTest/jsTest API tests |
| 7 Native (deferred, D23) | C ABI JSON→JSON, .NET/Python wrappers | TBD |

Task unit: one upstream file (or tight group) + its specs; tracked in `docs/porting/port-manifest.md`. Done = specs green on JVM+JS, zero golden exceptions, quirks logged, no out-of-scope edits.

## Test sources (D11)
1. 1:1 spec port; snapshot expectations from upstream `.snap`.
2. `examples/` → oracle cases.
3. AsyncAPI 3.x corpus (spec examples, parser-js/cli fixtures converted to 3.0, ZenWave references) × 12 output languages.
