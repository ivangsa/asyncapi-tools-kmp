# Open questions

- **OQ1 (D5):** Modelina owns JSON Schema `$ref` resolution to keep upstream naming. Revisit after parity: drive naming from JSRP `resolvedRefs` so Modelina only consumes resolved maps?
- **OQ2 (D5):** `$ref` + sibling keys precedence. Verified (M1.018): @apidevtools `$Ref.dereference` (checked v14.2.1 source; Modelina pins 11.7.3) = siblings first, siblings win; json-schema-ref-parser-kmp 0.9.24 `mergeSiblings` = siblings first, target wins. Same key order, different value on overlapping keys (e.g. `description` next to `$ref`). Proposal: JSRP option for sibling precedence; add an oracle case once a JSON Schema generator exists.
- **OQ3 (D7):** native boundary (phase 7): C ABI surface, JSON in/out schema, built-in preset registry, .NET/Python wrapper ownership.
- **OQ5:** following upstream after the port: re-pin cadence, how to diff upstream releases into port tasks.
- **OQ6 (D3/D4):** naming and API of the Avro opt-in (AsyncAPI Avro payloads + standalone `.avsc`).
- **OQ7:** upstream AsyncAPI processor walks v3 docs through parser-js v2-API downgrade (`ConvertDocumentParserAPIVersion`); confirm model order/naming parity on the corpus early in phase 3.

Closed: OQ4 → D17, OQ8 → `docs/map-contract.md`, OQ9 → D18, OQ11 → D21, OQ14 → D21 (R.007), OQ15 → Q14 (R.004).
- **OQ16 (D5, M1.018):** json-schema-ref-parser-kmp 0.9.24 `OnCircular.RESOLVE` leaves a `$ref` to a schema still being resolved (cycle) as a `{"$ref": ...}` map (target cached only after it completes). Modelina works around it (`input/JsonSchemaRefs.kt` `CircularRefs`: local leftover refs → same instance; external circular refs fail). Fix in JSRP and drop the workaround? Also: no map input API, so the processor serializes the named schema to JSON text (`jsonStringify`) and parses it back.
- **OQ17 (D5, M1.018):** upstream dereferences relative to `process.cwd()`; `processResolvingRefs(input, options, baseUri)` defaults to JSRP `memory://anonymous` (local + absolute refs only). OK, or default to the current directory on JVM/Node?
- **OQ10 (D15):** `FormatHelpers.indent` uses Kotlin `trim()`; JS `trim()` also strips U+001C..U+001F, U+FEFF. Add `jsTrim` only if a golden fails?
- **OQ18 (D19):** TS generator `constValueOf` replicates upstream truthy `const.value` checks (null/false/""/0 = no const) to match goldens. Upstream bug like Q15? Fix + oracle patch, or accept as rendering semantics.
