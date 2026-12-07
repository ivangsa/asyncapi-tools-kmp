# asyncapi-tools-kmp

Kotlin Multiplatform monorepo: `asyncapi-parser`, `asyncapi-modelina`, `asyncapi-cli`. Context: asyncapi/community#3664.
Be concise in commits and docs.

## Where things are
- `docs/decisions.md`: ADR log D1..Dn. Binding. Cite ids (e.g. "D14") in commits/comments when relevant.
- `docs/map-contract.md`, `docs/GLOSSARY.md`: parser → Modelina contract and vocabulary. Use glossary terms.
- `porting/modelina-port.md`, `porting/cli-port.md` (CLI + generator): scope, architecture, phases. `porting/port-manifest.md`: task list + status.
- `porting/upstream-quirks.md`, `porting/open-questions.md`.
- `.upstream/` (gitignored, read-only): pinned upstream sources. Create/refresh with `sh porting/tools/fetch-upstream.sh`.
- `oracle/`: Node harness + committed goldens (D10, D17).

## Build
- JDK 17+ (25 OK), Node 18+. `./gradlew build` = the verification command (JVM + JS tests).
- One module: `./gradlew :asyncapi-modelina:jvmTest`, `:asyncapi-modelina:jsNodeTest`, `--tests '*FooTest*'` for one class.
- New JS deps change `kotlin-js-store/yarn.lock`: run `./gradlew kotlinUpgradeYarnLock` and commit it.

## Porting rules (Modelina)
Clean Kotlin implementation with feature parity (D20): upstream TS defines WHAT (features + generated output); HOW is idiomatic Kotlin.

1. **Pick a task** from `porting/port-manifest.md`: lowest id `todo` whose `deps` are `done`. Set it `wip` in your first commit or at the end with the code; never leave a task `wip` when you stop.
2. **Read** the upstream src files and specs listed in the row, plus the already-ported Kotlin code they relate to.
3. **Implement** in `asyncapi-modelina/src/commonMain`, package `com.asyncapi.kmp.modelina.` + `metamodel` | `interpreter` | `input` | `split` | `constrain` | `render` | `generators.<lang>` | `util` | `jscompat` (D15). File layout free; KDoc `Upstream: src/<path>` on each file/class. Keep glossary concept names. Idiomatic Kotlin: typed models, data-class options with defaults, sealed types for unions, nullability instead of undefined/null juggling; no JS emulation (truthiness, prototype lookups, property bags, `DeepPartial`). Public API = what a Kotlin user needs to generate models (generators, options, presets, models they receive); everything else `internal`.
4. **Specs** (D11 as amended by D20) → `src/commonTest/kotlin/<package>/<Name>Test.kt`, test names = upstream `it(...)` text in backticks where it still applies. Port behavioral assertions idiomatically; drop tests of JS typing tricks, internal mocks or internal-structure snapshots, and list dropped tests in your commit body. Snapshots of generated code: compare with upstream `.snap` via the snap reader; never hand-copy snapshot text.
5. **Exactness** (D10, D19, D20): generated code must match goldens/snapshots byte-for-byte (after LF normalization). Known upstream bugs are FIXED: `// QUIRK Qn (fixed)` + row in `porting/upstream-quirks.md`; spec asserting the bug → fixed expectation + marker; affected golden → `oracle/patches/Qn.patch` + regenerate. Never relax a golden or add a test exception.
6. **JS semantics** (D15): `jscompat` only where JS behavior shows in generated text; add a helper only when a spec/golden on generated output needs it; cite the test in the commit. Regexes must behave the same on `java.util.regex` and JS `RegExp`.
7. **Graphs**: schema maps and models can be cyclic and shared. Never put them in hash-based collections or call `equals`/`hashCode`/`toString` on them (no data classes for graph nodes); use `IdentityMap`/`IdentitySet`.
8. **Common code only**: no `java.*`, no `kotlin.jvm` APIs, no platform APIs in `commonMain`; Java interop annotations (`@JvmOverloads`, `@JvmStatic`, `@JvmName`, `@JvmField`, `@file:JvmName`) are allowed and required on public API (D9). Sync API (D8): no `suspend` except the JSON-Schema-with-`$ref` entry point.
9. **Scope**: touch only your task's files (+ manifest/quirks rows); refactor already-ported code only as needed by your task, mention it in the commit. Missing dependency or blocking question → mark `blocked` with a one-line reason and add it to `porting/open-questions.md`. Do not port ahead.
10. **Done** = tests green on JVM and JS (`./gradlew :asyncapi-modelina:build`), no golden exceptions, quirks fixed + logged, manifest row `done`.

## Test helpers (`asyncapi-modelina/src/commonTest/.../testing` unless noted)
- `SnapFile.upstream("<dir>/__snapshots__/<Spec>.spec.ts.snap")[key]` + `assertMatchesSnapshot(snap, key, value)`. Key = jest name: describe blocks + test name + ` 1`.
- `prettyFormat(value)`: jest 27 pretty-format of strings/plain values (snapshot entries of generated code). No internal-structure snapshots (D20).
- `TestPaths.UPSTREAM_TEST`: pinned upstream fixtures (`sh porting/tools/sync-fixtures.sh` after re-pin). `readTextFile`/`readTextFileLf`, `readJsonFile(...).toPlain()` / `parseJson(text)` → map-contract values, `listFiles(dir)`.
- `Golden.load("<group>/<case>.json")` + `assertMatchesGolden(golden, models)`: oracle goldens. `generators/typescript/TypeScriptGoldensTest` runs every TS golden of every group (maps case options/presets to Kotlin; AsyncAPI inputs via the KMP parser; skips other generators and OpenAPI/Swagger/Avro inputs).
- `parseAsyncApi(text)`/`parseAsyncApiFile(path)` (`testing/AsyncApiInputs.kt`): AsyncAPI text → map contract via the KMP parser (test-only dependency, D1).
- `MockFn` (`jest.fn()` recorder: `calls`, `assertCalledTimes`, `assertCalledWith` on plain values), `MockLogger` (`ModelLogger` with a `MockFn` per level; inject it, there is no global logger, D21).
- `mockedTypeMapping`/`mockedConstraints` + `MockedTypeMappingCalls`/`MockedConstraintsCalls`, `clearConstrainerMocks()` (upstream `TestConstrainer`).
- `TestGenerator`/`TestRenderer`/`TestOptions`/`TestPreset`/`TestCommonPreset` (upstream `TestUtils/TestGenerator.ts`, `TestRenderers.ts`): generic generator/renderer; `TestGenerator(constrain = ...)` plugs a constrainer.
- `interpreter/InterpreterTestAccess.kt`: `obj(...)`/`arr(...)` JSON literals, `interpretSchema(schema, allowInheritance=…, dialect=…, logger=…)`, `combineSchema`, read-only `CommonModel` views (`typeValue`, `property(name)`, `itemModel`, `tupleModels`, `constValue`, ...). Interpreter specs use only these.
- Also: `IdentityMap`/`IdentitySet` (`util`), `jsonStringify`, `jsNumberToString`, `jsonValueEquals`, change-case functions (`jscompat`).

## Oracle (`oracle/`, Node 18+)
- `npm ci && npm run build-modelina` once (builds pinned Modelina into `oracle/.modelina`).
- `build-modelina.sh` applies `oracle/patches/*.patch` (sorted; quirk fixes, D19) and records them in `.modelina/PINNED` (e.g. `f8e205b+Q2+Q8`), which goldens show as `modelina`. Patches with `node_modules/` paths (parser-js, schema parsers) apply after `npm ci`.
- Add a case `oracle/cases/<group>/<name>.json` (format in `oracle/run.mjs`), then `npm run goldens [-- <filter>]`; commit case + golden.
- `npm run jscompat` regenerates jscompat expected values.
- `npm run parser-goldens`: parser-js (+ avro/openapi schema parsers) on `oracle/parser/cases/*.yaml` → `oracle/parser/goldens` (asyncapi-parser parity tests, D2/D4). `MODELINA_DIR=<path>/oracle/.modelina` to reuse a build from another checkout.

## Commits
- One task per commit: `port(M1.009): CommonModel` (task id + upstream name). Infra: `build: ...`, `docs: ...`, `test: ...`.
- Body only if non-obvious (quirks added, jscompat additions, deviations).
