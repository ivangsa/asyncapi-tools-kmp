# Map contract (parser → Modelina)

Status: draft, built decision by decision (see decisions.md). Docs only, no module; enforced by parser conformance test + Modelina `requireContract` + oracle end-to-end cases (D13).

## Shape
- JSON-like graph of plain Kotlin values: `Map<String, Any?>` (insertion-ordered), `List<Any?>`, `String`, `Long`/`Double` (numbers), `Boolean`, `null`.

## Semantics applied by the producer
- `$ref` resolved and inlined (D1).
- `allOf` NOT merged (D1). Producer must not call `mergeAllOf()`.
- Naming (AsyncAPI input): producer MUST add parser-js `x-parser-schema-id` and `x-parser-message-name` exactly as parser-js `anonymousNaming` does (D2; KMP: `assignParserIds()`). Modelina reads, never recomputes. Coverage is parser-js's, not "every schema": every message gets a name; schemas get an id when reached by parser-js traversal (component schemas, 2.x parameter schemas, message headers/payloads and their subschemas; `properties`/`additionalProperties`/`patternProperties`/`propertyNames` only under `type` containing `object`, `items`/`additionalItems`/`contains` only under `type` containing `array`; Q15). Boolean schemas carry no id. 3.x also gets `x-parser-unique-object-id` on channels/operations/messages.
- Node identity is meaningful: same resolved target ⇒ same instance; cycles are real cyclic references. Consumers must use identity-keyed maps, never structural `equals`/`hashCode` on nodes.
- Message payloads are JSON Schema. Non-JSON-Schema `schemaFormat` (Avro, OpenAPI) converted by producer exactly as parser-js `parseSchemas` (D4; KMP: `convertSchemaFormats()`, before naming): 2.x message `payload` replaced, original in the message's `x-parser-original-payload`; 3.x multi-format schemas keep their `{schemaFormat, schema}` wrapper, `schema` replaced, original in the wrapper's `x-parser-original-payload`. `schemaFormat` is left as is: it is the original format (parser-js 3.x does not write `x-parser-original-schema-format`; only its old-API converter does). Converted schemas are fresh trees (no sharing with other payloads; Avro named types and cycles are shared within one schema). 2.x Avro messages also get `bindings.kafka.key` converted, original in `x-parser-original-bindings-kafka-key`.
- AsyncAPI documents: `3.*` only (D3, D12).
- All `x-*` extensions preserved untouched: exposed to presets via `model.originalInput` (upstream copies `schema.json()`, `AsyncAPIInputProcessor.ts:220`).
- AsyncAPI: `x-parser-schema-id` must be unique per distinct schema. Modelina caches by id string, not identity (`AsyncAPIInputProcessor.ts:216`); same id ⇒ treated as same schema. `<anonymous-schema-N>` → `anonymous_schema_N` (`:204-214`).
