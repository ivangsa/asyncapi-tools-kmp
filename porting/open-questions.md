# Open questions

- **OQ1 (D5):** Modelina owns JSON Schema `$ref` resolution to keep upstream naming. Revisit after parity: drive naming from JSRP `resolvedRefs` so Modelina only consumes resolved maps?
- **OQ2 (D5):** `$ref` + sibling keys precedence: JSRP (resolved wins) vs @apidevtools (believed siblings win, unverified). Decide whether JSRP gets an option once the oracle shows a diff.
- **OQ3 (D7):** native boundary (phase 7): C ABI surface, JSON in/out schema, built-in preset registry, .NET/Python wrapper ownership.
- **OQ5:** following upstream after the port: re-pin cadence, how to diff upstream releases into port tasks.
- **OQ6 (D3/D4):** naming and API of the Avro opt-in (AsyncAPI Avro payloads + standalone `.avsc`).
- **OQ7:** upstream AsyncAPI processor walks v3 docs through parser-js v2-API downgrade (`ConvertDocumentParserAPIVersion`); confirm model order/naming parity on the corpus early in phase 3.

Closed: OQ4 → D17, OQ8 → `docs/map-contract.md`, OQ9 → D18.
- **OQ10 (D15):** `FormatHelpers.indent` uses Kotlin `trim()`; JS `trim()` also strips U+001C..U+001F, U+FEFF. Add `jsTrim` only if a golden fails?
- **OQ15 (R.003):** tuple `items` with an uninterpretable (`false`) entry before others (`items: [false, {...}]`): upstream builds a sparse array (later `CommonModelToMetaModel` reads `undefined`); port throws in `jsArraySet`. Decide in R.004 (`Items.Tuple`): skip hole, AnyModel, or error. Probably a quirk.
