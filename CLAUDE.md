# asyncapi-tools-kmp

Kotlin Multiplatform monorepo: `asyncapi-parser`, `asyncapi-modelina`, `asyncapi-cli`. Context: asyncapi/community#3664.
Be concise in commits and docs.

## Where things are
- `docs/decisions.md`: ADR log D1..Dn. Binding. Cite ids (e.g. "D14") in commits/comments when relevant.
- `docs/map-contract.md`, `docs/GLOSSARY.md`: parser → Modelina contract and vocabulary. Use glossary terms.
- `porting/modelina-port.md`: scope, architecture, phases. `porting/port-manifest.md`: task list + status.
- `porting/upstream-quirks.md`, `porting/open-questions.md`.
- `.upstream/` (gitignored, read-only): pinned upstream sources. Create/refresh with `sh porting/tools/fetch-upstream.sh`.
- `oracle/`: Node harness + committed goldens (D10, D17).

## Build
- JDK 17+ (25 OK), Node 18+. `./gradlew build` = the verification command (JVM + JS tests).
- One module: `./gradlew :asyncapi-modelina:jvmTest`, `:asyncapi-modelina:jsNodeTest`, `--tests '*FooTest*'` for one class.
- New JS deps change `kotlin-js-store/yarn.lock`: run `./gradlew kotlinUpgradeYarnLock` and commit it.

## Porting rules (Modelina)
The upstream TS code is the spec: port WHAT it does exactly; decisions only cover HOW.

1. **Pick a task** from `porting/port-manifest.md`: lowest id `todo` whose `deps` are `done`. Set it `wip` in your first commit or at the end with the code; never leave a task `wip` when you stop.
2. **Read** the upstream src files and specs listed in the row, plus anything they import that is already ported.
3. **Port** to `asyncapi-modelina/src/commonMain`. Package mapping (`com.asyncapi.kmp.modelina.` +):
   | upstream | package |
   |---|---|
   | `models/*`, `helpers/CommonModelToMetaModel.ts` | `metamodel` |
   | `interpreter/*` | `interpreter` |
   | `processors/*` | `input` |
   | `helpers/Splitter.ts` | `split` |
   | `helpers/{Constrain*,Constraints,MetaModelToConstrained,TypeHelpers,ConstrainedTypes}.ts` | `constrain` |
   | `generators/Abstract*.ts`, `helpers/{PresetHelpers,DependencyHelpers,FilterHelpers}.ts` | `render` |
   | `generators/<lang>/**` | `generators.<lang>` (keep sub-dirs: `constrainer`, `presets`, `renderers`) |
   | `helpers/FormatHelpers.ts`, `utils/*` | `util` |
   | JS-semantics shims (D15) | `jscompat` |
   Same class/function names as upstream; one Kotlin file per upstream file. Public API only where upstream exports it from `src/index.ts`; everything else `internal`.
4. **Port the specs 1:1** (D11) to `src/commonTest/kotlin/<same package>/<Name>Test.kt`. Test names = upstream `it(...)` text in backticks. `toMatchSnapshot()` → compare with the upstream `.snap` entry via the snap reader (M0.005); never hand-copy snapshot text into tests.
5. **Exactness** (D10, D19): output must match upstream text byte-for-byte (after LF normalization), except for known upstream bugs, which are FIXED, not replicated (D19): add `// QUIRK Qn (fixed)` + a row in `porting/upstream-quirks.md` (upstream behavior vs ours); a spec asserting the bug is ported with the fixed expectation and the marker; a golden affected by the fix gets `oracle/patches/Qn.patch` (minimal upstream TS patch) and is regenerated. Never relax a golden or add a test exception. JS-semantics differences that are not bugs (number formatting, key order, etc.) are still matched (D15).
6. **JS semantics** (D15): only `jscompat` helpers that already exist, or add one when a ported spec/golden fails because of JS vs Kotlin behavior; cite the failing test in the commit. Regexes must behave the same on `java.util.regex` and JS `RegExp`.
7. **Graphs**: schema maps can be cyclic and shared. Never put them in hash-based collections or call `equals`/`hashCode`/`toString` on them; use `IdentityMap`/`IdentitySet` (M0.002).
8. **Common code only**: no `java.*`, no `kotlin.jvm`, no platform APIs in `commonMain`. Sync API (D8): no `suspend` except the JSON-Schema-with-`$ref` entry point.
9. **Scope**: touch only files of your task (+ manifest/quirks rows). Missing dependency or a blocking question → mark `blocked` with a one-line reason in the manifest and add it to `porting/open-questions.md`. Do not port ahead.
10. **Done** = ported specs green on JVM and JS (`./gradlew :asyncapi-modelina:build`), no golden exceptions, quirks fixed + logged, manifest row `done`.

## Test helpers (`asyncapi-modelina/src/commonTest/.../testing`)
- `SnapFile.upstream("<dir>/__snapshots__/<Spec>.spec.ts.snap")[key]` + `assertMatchesSnapshot(snap, key, value)`. Key = jest name: describe blocks + test name + ` 1`.
- `prettyFormat(value)`: jest 27 pretty-format. Ported model classes implement `JsPrettyObject` in test code (constructor name + JS own props; `JsUndefined` for undefined).
- `TestPaths.UPSTREAM_TEST`: pinned upstream fixtures (`sh porting/tools/sync-fixtures.sh` after re-pin). `readTextFile`, `readJsonFile(...).toPlain()` → map-contract values.
- `Golden.load("<group>/<case>.json")` + `assertMatchesGolden(golden, models)`: oracle goldens.
- `IdentityMap`/`IdentitySet` (`util`), `jsonStringify`, `jsNumberToString`, change-case functions (`jscompat`).

## Oracle (`oracle/`, Node 18+)
- `npm ci && npm run build-modelina` once (builds pinned Modelina into `oracle/.modelina`).
- `build-modelina.sh` applies `oracle/patches/*.patch` (sorted; quirk fixes, D19) and records them in `.modelina/PINNED` (e.g. `f8e205b+Q2+Q8`), which goldens show as `modelina`.
- Add a case `oracle/cases/<group>/<name>.json` (format in `oracle/run.mjs`), then `npm run goldens [-- <filter>]`; commit case + golden.
- `npm run jscompat` regenerates jscompat expected values.

## Commits
- One task per commit: `port(M1.009): CommonModel` (task id + upstream name). Infra: `build: ...`, `docs: ...`, `test: ...`.
- Body only if non-obvious (quirks added, jscompat additions, deviations).
