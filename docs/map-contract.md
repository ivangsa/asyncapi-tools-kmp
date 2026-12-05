# Map contract (parser → Modelina)

Status: draft, built decision by decision (see decisions.md). Docs only, no module; enforced by parser conformance test + Modelina `requireContract` + oracle end-to-end cases (D13).

## Shape
- JSON-like graph of plain Kotlin values: `Map<String, Any?>` (insertion-ordered), `List<Any?>`, `String`, `Long`/`Double` (numbers), `Boolean`, `null`.

## Semantics applied by the producer
- `$ref` resolved and inlined (D1).
- `allOf` NOT merged (D1). Producer must not call `mergeAllOf()`.
- Naming (AsyncAPI input): producer MUST add parser-js `x-parser-schema-id` (every schema) and `x-parser-message-name` (every message), same algorithm as parser-js `anonymousNaming` (D2). Modelina reads, never recomputes.
- Node identity is meaningful: same resolved target ⇒ same instance; cycles are real cyclic references. Consumers must use identity-keyed maps, never structural `equals`/`hashCode` on nodes.
- Message payloads are JSON Schema. Non-JSON-Schema `schemaFormat` (Avro, OpenAPI) converted by producer; original kept in `x-parser-original-schema-format` / `x-parser-original-payload` (D4).
- AsyncAPI documents: `3.*` only (D3, D12).
- All `x-*` extensions preserved untouched: exposed to presets via `model.originalInput` (upstream copies `schema.json()`, `AsyncAPIInputProcessor.ts:220`).
- AsyncAPI: `x-parser-schema-id` must be unique per distinct schema. Modelina caches by id string, not identity (`AsyncAPIInputProcessor.ts:216`); same id ⇒ treated as same schema. `<anonymous-schema-N>` → `anonymous_schema_N` (`:204-214`).
