# asyncapi-tools-kmp

Kotlin Multiplatform monorepo: `asyncapi-parser`, `asyncapi-modelina`, `asyncapi-engine` (D43), `asyncapi-cli`, `asyncapi-tools`, `asyncapi-generator`, `asyncapi-generator-html`, `asyncapi-maven-plugin`, `handlebars-kmp` (D41). External deps: json-schema-ref-parser-kmp, `io.zenwave360.js:js-interpreter-kmp` (D42). Context: asyncapi/community#3664.
Be concise in commits and docs.

## Where things are
- `docs/decisions.md`: ADR log D1..Dn. Binding. Cite ids (e.g. "D14") in commits/comments when relevant.
- `docs/map-contract.md`, `docs/GLOSSARY.md`: parser → Modelina contract and vocabulary. Use glossary terms.
- `docs/porting/modelina-port.md`, `docs/porting/cli-port.md` (CLI + generator): scope, architecture, phases. `docs/porting/port-manifest.md`: task list + status.
- `docs/porting/upstream-quirks.md`, `docs/porting/open-questions.md`.
- `.upstream/` (gitignored, read-only): pinned upstream sources. Create/refresh with `sh docs/porting/tools/fetch-upstream.sh`.
- `testing/oracle/`: Node harness + committed goldens (D10, D17, D31).
- `docs/porting/rules/<area>.md`: per-module rules for phases J/H/C/G/D (below).

## Build
- JDK 17+ (25 OK), Node 18+. `./gradlew build` = the verification command (JVM + JS tests).
- One module: `./gradlew :asyncapi-modelina:jvmTest`, `:asyncapi-modelina:jsNodeTest`, `--tests '*FooTest*'` for one class.
- New JS deps change `kotlin-js-store/yarn.lock`: run `./gradlew kotlinUpgradeYarnLock` and commit it.

## Task workflow (all manifest phases)
Upstream defines WHAT (features, observable output, exit codes); HOW is idiomatic Kotlin (D20, applied to every module).

1. **Pick a task** from `docs/porting/port-manifest.md` (any phase section): lowest id `todo` in your assigned phase whose `deps` are `done`. Set it `wip` in your first commit or at the end with the code; never leave a task `wip` when you stop.
2. **Read** the upstream files/specs listed in the row (`.upstream/`), the decisions it cites, and the already-ported Kotlin code it relates to.
3. **Implement** in the module's `src/commonMain`, package `com.asyncapi.kmp.<module>` (+ module rules). KDoc `Upstream: <path>` on each file/class ported from upstream. Keep glossary concept names. Public API = what a user of the module needs; everything else `internal`.
4. **Tests** in `src/commonTest/kotlin/<package>/<Name>Test.kt`, green on JVM and JS. Port upstream behavioral tests idiomatically (names = upstream test text in backticks where it applies); list dropped tests in the commit body.
5. **Upstream bugs are FIXED** (D19): `// QUIRK Qn (fixed)` + row in `docs/porting/upstream-quirks.md`; oracle patch + regenerated golden when a golden is affected. Never relax a golden or add a test exception. Quirk id ranges: J Q200–249 (external repo, D42), H Q250–299, C Q300–349, G Q350–399, tools Q400–449.
6. **Common code only**: no `java.*`, no `kotlin.jvm` APIs, no platform APIs in `commonMain` (platform code = `internal expect`/`actual`); Java interop annotations (`@JvmOverloads`, `@JvmStatic`, `@JvmName`, `@JvmField`, `@file:JvmName`) are allowed and required on public API (D9). Regexes behave the same on `java.util.regex` and JS `RegExp` (D15).
7. **Graphs**: documents, schema maps, models and JS values can be cyclic and shared. Never put them in hash-based collections or call `equals`/`hashCode`/`toString` on them (no data classes for graph nodes); use `IdentityMap`/`IdentitySet`.
8. **Scope**: touch only your task's files (+ manifest/quirks/OQ rows); refactor existing code only as the task needs, mention it in the commit. New modules: add to `settings.gradle.kts` with the `asyncapi.kmp-library` convention plugin. Missing dependency or blocking question → mark `blocked` with a one-line reason + row in `docs/porting/open-questions.md`. Do not work ahead. Design contradiction → open question, don't decide.
9. **Done** = `./gradlew :<module>:build` green (JVM + JS), oracle/spec suites of the task green with no exceptions, quirks fixed + logged, manifest row `done`.

Module rules (binding, read the one for your task):
- Modelina (phases M, R): below.
- `handlebars-kmp` (H): [docs/porting/rules/libs.md](docs/porting/rules/libs.md). `js-interpreter-kmp` (J) moved to its own repo (D42): no new J tasks here.
- `asyncapi-parser` additions (G.001, C.009–C.010, C.012): [docs/porting/rules/parser.md](docs/porting/rules/parser.md).
- `asyncapi-cli` + `asyncapi-engine` (C, D43): [docs/porting/rules/cli.md](docs/porting/rules/cli.md).
- `asyncapi-generator` (G): [docs/porting/rules/generator.md](docs/porting/rules/generator.md).
- `asyncapi-tools` (C.014–C.016): [docs/porting/rules/tools.md](docs/porting/rules/tools.md).

## Modelina rules
- **Packages**: `com.asyncapi.kmp.modelina.` + `metamodel` | `interpreter` | `input` | `split` | `constrain` | `render` | `generators.<lang>` | `util` | `jscompat` (D15). Idiomatic Kotlin: typed models, data-class options with defaults (+ Java builders, D9), sealed types for unions, nullability instead of undefined/null juggling; no JS emulation (truthiness, prototype lookups, property bags, `DeepPartial`).
- **Specs** (D11 as amended by D20): drop tests of JS typing tricks, internal mocks or internal-structure snapshots. Snapshots of generated code: compare with upstream `.snap` via the snap reader; never hand-copy snapshot text.
- **Exactness** (D10, D19, D20): generated code matches goldens/snapshots byte-for-byte (after LF normalization). Spec asserting an upstream bug → fixed expectation + marker; affected golden → `testing/oracle/patches/Qn.patch` + regenerate.
- **JS semantics** (D15): `jscompat` only where JS behavior shows in generated text; add a helper only when a spec/golden on generated output needs it; cite the test in the commit.
- **Sync API** (D8): no `suspend` except the JSON-Schema-with-`$ref` entry points (+ JVM blocking wrappers).

## Test helpers (`asyncapi-modelina/src/commonTest/.../testing` unless noted)
- `SnapFile.upstream("<dir>/__snapshots__/<Spec>.spec.ts.snap")[key]` + `assertMatchesSnapshot(snap, key, value)`. Key = jest name: describe blocks + test name + ` 1`.
- `prettyFormat(value)`: jest 27 pretty-format of strings/plain values (snapshot entries of generated code). No internal-structure snapshots (D20).
- `TestPaths.UPSTREAM_TEST`: pinned upstream fixtures (`sh docs/porting/tools/sync-fixtures.sh` after re-pin). `readTextFile`/`readTextFileLf`, `readJsonFile(...).toPlain()` / `parseJson(text)` → map-contract values, `listFiles(dir)`.
- `Golden.load("<group>/<case>.json")` + `assertMatchesGolden(golden, models)`: oracle goldens. `generators/typescript/TypeScriptGoldensTest` runs every TS golden of every group (maps case options/presets to Kotlin; AsyncAPI inputs via the KMP parser; skips other generators and OpenAPI/Swagger/Avro inputs).
- `parseAsyncApi(text)`/`parseAsyncApiFile(path)` (`testing/AsyncApiInputs.kt`): AsyncAPI text → map contract via the KMP parser (test-only dependency, D1).
- `MockFn` (`jest.fn()` recorder: `calls`, `assertCalledTimes`, `assertCalledWith` on plain values), `MockLogger` (`ModelLogger` with a `MockFn` per level; inject it, there is no global logger, D21).
- `mockedTypeMapping`/`mockedConstraints` + `MockedTypeMappingCalls`/`MockedConstraintsCalls`, `clearConstrainerMocks()` (upstream `TestConstrainer`).
- `TestGenerator`/`TestRenderer`/`TestOptions`/`TestPreset`/`TestCommonPreset` (upstream `TestUtils/TestGenerator.ts`, `TestRenderers.ts`): generic generator/renderer; `TestGenerator(constrain = ...)` plugs a constrainer.
- `interpreter/InterpreterTestAccess.kt`: `obj(...)`/`arr(...)` JSON literals, `interpretSchema(schema, allowInheritance=…, dialect=…, logger=…)`, `combineSchema`, read-only `CommonModel` views (`typeValue`, `property(name)`, `itemModel`, `tupleModels`, `constValue`, ...). Interpreter specs use only these.
- Also: `IdentityMap`/`IdentitySet` (`util`), `jsonStringify`, `jsNumberToString`, `jsonValueEquals`, change-case functions (`jscompat`).

## Oracle (`testing/oracle/`, Node 18+)
- `npm ci && npm run build-modelina` once (builds pinned Modelina into `testing/oracle/.modelina`).
- `build-modelina.sh` applies `testing/oracle/patches/*.patch` (sorted; quirk fixes, D19) and records them in `.modelina/PINNED` (e.g. `f8e205b+Q2+Q8`), which goldens show as `modelina`. Patches with `node_modules/` paths (parser-js, schema parsers) apply after `npm ci`.
- Add a case `testing/oracle/cases/<group>/<name>.json` (format in `testing/oracle/run.mjs`), then `npm run goldens [-- <filter>]`; commit case + golden.
- `npm run jscompat` regenerates jscompat expected values.
- `npm run parser-goldens`: parser-js (+ avro/openapi schema parsers) on `testing/oracle/parser/cases/*.yaml` → `testing/oracle/parser/goldens` (asyncapi-parser parity tests, D2/D4). `MODELINA_DIR=<path>/testing/oracle/.modelina` to reuse a build from another checkout.

- `UPSTREAM_DIR=<checkout>/.upstream` lets a worktree build the oracle against the main checkout's pinned sources (never symlink `.upstream`).
- `testing/oracle/cli` (D31, built by C.001): pinned `@asyncapi/cli@6.3.1` (+ bundler/optimizer/diff) on `testing/oracle/cli/cases/*.json` → goldens (exit code, `--json` stdout, file tree). Equality per command: `generate models` exit code + error code (file contents vs `testing/oracle/goldens`, OQ25); `validate` exit code + (pointer, severity) set; `bundle`/`optimize`/`format`/`pretty` document equal as value incl. key order; `diff` change list + exit code; exit codes identical where flags are shared. Commands (Node ≥ 24.11): `cd testing/oracle/cli && npm ci && npm run cli-goldens [-- <filter>]`; add a case `testing/oracle/cli/cases/<group>/<name>.json` (format in `testing/oracle/cli/run.mjs`), commit case + golden.
- `npm run parser-validate-goldens` (C.009): parser-js 3.6.0 `validate` (@asyncapi/specs 6.11.1) on the D11 corpus (`inputs/asyncapi`, `cli/fixtures`, `parser/validate-cases`, parser-js `test/ruleset/rules` scenarios via `UPSTREAM_DIR`) → `testing/oracle/parser/validate-goldens` (structure, `asyncapi-is-asyncapi`, load/ref diagnostics: code, pointer, severity, source). `validate()` (C.010) compares (source, pointer, severity) sets (D28).
- `testing/oracle/sampler` (D39, G.009): pinned openapi-sampler 1.3.1 (+ `sampler/patches/Qn.patch` quirk fixes, pin shows `1.3.1+Q371`) on the D11 corpus schemas (`inputs/asyncapi` payloads/headers, `components.schemas`) → `sampler/goldens/<doc>.json`. `cd testing/oracle/sampler && npm ci && npm run sampler-goldens [-- <filter>]`; `sampleOf` compared as value incl. key order.
- `testing/oracle/markdown` (D39, G.010): `@asyncapi/generator` 3.5.2 + markdown-template 2.0.0 (+ `markdown/patches/Qn.patch`, pin `2.0.0+Q373+Q374+Q375+Q376`) on the D11 corpus + `cli/fixtures` 3.x docs, param variants → `markdown/goldens/<case>.md` + `index.json`. `cd testing/oracle/markdown && npm ci && npm run markdown-goldens [-- <filter>]` (Node ≥ 24.11); byte-exact after LF.
- handlebars: handlebars.js `spec/` + mustache spec (H.001/H.005). These run in Gradle, no Node.

## Commits
- One task per commit. Ports: `port(<id>): <upstream name>` (e.g. `port(M1.009): CommonModel`, `port(J.002): lexer`). New features (CLI commands, generator engine, own APIs): `feat(<id>): ...`. Infra: `build: ...`, `docs: ...`, `test: ...`.
- Body only if non-obvious (quirks added, jscompat additions, deviations).
