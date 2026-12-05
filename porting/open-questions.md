# Open questions

- **OQ1 (D5):** Modelina owns JSON Schema `$ref` resolution to keep upstream naming. Revisit after parity: drive naming from JSRP `resolvedRefs` so Modelina only consumes resolved maps?
- **OQ2 (D5):** `$ref` + sibling keys precedence: JSRP (resolved wins) vs @apidevtools (believed siblings win, unverified). Decide whether JSRP gets an option once the oracle shows a diff.
- **OQ3 (D7):** native boundary (phase 7): C ABI surface, JSON in/out schema, built-in preset registry, .NET/Python wrapper ownership.
- **OQ5:** following upstream after the port: re-pin cadence, how to diff upstream releases into port tasks.
- **OQ6 (D3/D4):** naming and API of the Avro opt-in (AsyncAPI Avro payloads + standalone `.avsc`).
- **OQ7:** upstream AsyncAPI processor walks v3 docs through parser-js v2-API downgrade (`ConvertDocumentParserAPIVersion`); confirm model order/naming parity on the corpus early in phase 3.

Closed: OQ4 → D17, OQ8 → `docs/map-contract.md`, OQ9 → D18.
- **OQ10 (D15):** `FormatHelpers.indent` uses Kotlin `trim()`; JS `trim()` also strips U+001C..U+001F, U+FEFF. Add `jsTrim` only if a golden fails?
- **OQ11 (M1.014):** Draft4/6/7 (and later OpenAPI/Swagger/AsyncAPI schema models) have no common type; interpreter needs the union. Add internal `SchemaProps` interface (`props`/`has`/`get`) when porting M1.014? Also `JsPrettyObject` for `originalInput` snapshots in test code.
- **OQ12 (D14):** Q11 (Object.prototype key collisions in `CommonModel`) not replicated: deliberate deviation for property names `constructor`/`toString`/`__proto__`. Accept, or replicate via jscompat prototype-key list?
- **OQ13:** shared internal "JS object with props" base (`props`/`get`/`set`/`has`/`objectEntries`) for CommonModel + Draft4/6/7 (+ later schema models); needed by M1.014 (`interpretName`, `getFromOriginalInput`). Do it in M1.014. Supersedes OQ11 part 1.
