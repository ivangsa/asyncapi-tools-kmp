# Skipped upstream examples (D11 layer 2)

Examples under `.upstream/modelina/examples/` with no oracle case, and why.

| example | reason |
|---|---|
| adapting-input-and-output | custom inline preset functions |
| asyncapi-from-parser | input is a parser-js AsyncAPIDocument object (same document as asyncapi-from-object) |
| asyncapi-from-v1-parser | input is a parser v1 document object, AsyncAPI 2.x (D3) |
| asyncapi-raml-schema | RAML schema format not in scope (D3) |
| change-type-mapping | custom typeMapping function |
| change-type-mapping-with-dependency | custom typeMapping function |
| csharp-overwrite-enum-naming | custom constraints function |
| csharp-use-inheritance | custom inline preset functions |
| generate-to-files | file output (generateToFiles) |
| include-custom-function | custom inline preset functions |
| integrate-with-maven | integration project, no index.ts |
| integrate-with-next | integration project, no index.ts |
| integrate-with-react | integration project, no index.ts |
| java-custom-type-mappings | custom typeMapping functions |
| java-from-typescript-type | TypeScript-type input not in scope (D3) |
| java-from-typescript-type-with-options | TypeScript-type input not in scope (D3) |
| meta-model | input is a hand-built InputMetaModel object |
| overwrite-default-constraint | custom constraints functions |
| overwrite-naming-formatting | custom constraints function |
| rust-generate-crate | file output (RustFileGenerator.generateToPackage) |
| typescript-generate-jsonbinpack | TS_JSONBINPACK_PRESET excluded (async, Node-only; D8) |
| xsd-to-typescript | XSD input not in scope (D3) |
