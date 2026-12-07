# Open questions

- **OQ1 (D5):** Modelina owns JSON Schema `$ref` resolution to keep upstream naming. Revisit after parity: drive naming from JSRP `resolvedRefs` so Modelina only consumes resolved maps?
- **OQ2 (D5):** `$ref` + sibling keys precedence. Verified (M1.018): @apidevtools `$Ref.dereference` (checked v14.2.1 source; Modelina pins 11.7.3) = siblings first, siblings win; json-schema-ref-parser-kmp 0.9.24 `mergeSiblings` = siblings first, target wins. Same key order, different value on overlapping keys (e.g. `description` next to `$ref`). Proposal: JSRP option for sibling precedence; add an oracle case once a JSON Schema generator exists.
- **OQ3 (D7, deferred by D23):** native boundary (phase 7): C ABI surface, JSON in/out schema, built-in preset registry, .NET/Python wrapper ownership.
- **OQ5:** following upstream after the port: re-pin cadence, how to diff upstream releases into port tasks.
- ~~**OQ7:**~~ upstream AsyncAPI processor walks v3 docs through parser-js v2-API downgrade (`ConvertDocumentParserAPIVersion`); confirm model order/naming parity on the corpus early in phase 3. **Closed (M3.004):** the downgrade only applies to parser-js *document* input; raw/text/file input (all oracle cases) is parsed with multi-parser `NewParser(3)` = parser-js 3.6.0 and walked with its v3 API. KMP input is the map (= raw path), so the port walks like parser-js v3 models (`channels()` → `channel.operations()` by `x-parser-unique-object-id` → reply messages / reply channel messages → operation messages; no channels → `allMessages()`); corpus order/naming identical (asyncapi TS goldens pass).

Closed: OQ4 → D17, OQ6 → D22, OQ7 → M3.004, OQ8 → `docs/map-contract.md`, OQ9 → D18, OQ11 → D21, OQ14 → D21 (R.007), OQ15 → Q14 (R.004).
- **OQ16 (D5, M1.018):** json-schema-ref-parser-kmp 0.9.24 `OnCircular.RESOLVE` leaves a `$ref` to a schema still being resolved (cycle) as a `{"$ref": ...}` map (target cached only after it completes). Modelina works around it (`input/JsonSchemaRefs.kt` `CircularRefs`: local leftover refs → same instance; external circular refs fail). Fix in JSRP and drop the workaround? Also: no map input API, so the processor serializes the named schema to JSON text (`jsonStringify`) and parses it back.
- **OQ17 (D5, M1.018):** upstream dereferences relative to `process.cwd()`; `processResolvingRefs(input, options, baseUri)` defaults to JSRP `memory://anonymous` (local + absolute refs only). OK, or default to the current directory on JVM/Node?
- **OQ10 (D15):** `FormatHelpers.indent` uses Kotlin `trim()`; JS `trim()` also strips U+001C..U+001F, U+FEFF. Add `jsTrim` only if a golden fails?
- **OQ18 (D19):** TS generator `constValueOf` replicates upstream truthy `const.value` checks (null/false/""/0 = no const) to match goldens. Upstream bug like Q15? Fix + oracle patch, or accept as rendering semantics.
- **OQ19 (D28, C.009):** json-schema-validator-objects draft-07 support and error pointers on `@asyncapi/specs` schemas; fallback own draft-07 subset.
- **OQ20 (D41):** Maven/Gradle plugins for generator/models: needed, after the CLI is validated.
- **OQ21 (D38, J.001):** karate-v2 `karate-js` syntax scope and test262 subset to pin.
- **OQ22 (D30):** json-schema-ref-parser-kmp HTTP loader (auth, proxy) on the JS target: unverified.
- **OQ23 (D28, D39):** pins for `@asyncapi/specs` and the `@asyncapi/react-component` standalone bundle; update process.
- **OQ24 (D28):** owner and AsyncAPI spec version matrix/deprecation policy for `validate()`.
