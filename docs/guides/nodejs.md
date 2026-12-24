# Node.js

Node.js 18+, ES modules, no other npm dependency.

| package | |
|---|---|
| `@asyncapi/parser-kmp` | library: parse, validate and navigate documents, with TypeScript types |
| `@asyncapi/cli-kmp` | the [CLI](cli.md), generators included |

Not on npm yet. From this repository: `./gradlew :asyncapi-parser:npmPackage`, then
`npm install <repo>/asyncapi-parser/build/npm` in your project (`:asyncapi-cli:npmPackage` for the CLI).

## Parse and navigate

```js
import { Parser, fromFile } from '@asyncapi/parser-kmp';

const { document, diagnostics } = await fromFile(new Parser(), 'asyncapi.yml').parse();
if (!document) {
  for (const { path, message } of diagnostics) console.error(path.join('.'), message);
  process.exit(1);
}

for (const operation of document.operations().filterBySend()) {
  for (const message of operation.messages()) {
    console.log(operation.id(), message.name(), message.payload()?.property('orderId')?.type());
  }
}
```

The methods are those of the AsyncAPI Parser-API (the "intent API") as in `@asyncapi/parser` 3: `document.channels()`,
`channel.operations()`, `message.payload()`, `operation.reply()`, collections with `all()`, `get(id)`, `filterBy(...)`. The
types list all of them: [index.d.ts](../../asyncapi-parser/npm/index.d.ts).

- `parse(input)` takes YAML or JSON text or an object. Relative `$ref`s need to know where the text came from: use
  `fromFile`, `fromURL` or `parse(input, { source })`.
- `document` is `undefined` when a diagnostic is an error (`severity` 0). `validate(input)` returns only the diagnostics.
- `model.json()` is the plain resolved object, for whatever has no method. Recursive schemas make it cyclic: do not
  `JSON.stringify` it blindly.
- Avro and OpenAPI payloads arrive converted to JSON Schema; `schema.original()` is the source.

## Coming from `@asyncapi/parser`

- ES modules only: `import`, or `await import(...)` from CommonJS.
- AsyncAPI 3.x models. A 2.x document is validated and resolved, but only `version()`, `info()` and `json()` read it.
- Validation covers the structure and the references, not Spectral's semantic rules or custom rulesets.
- `securityRequirements`, `externalDocs`, message examples, `correlationId` and traits have no method: use `json()`.
- `message.operations()` and `messages().filterBySend()` return the operations that use the message; in
  `@asyncapi/parser` 3.6 they come back empty for AsyncAPI 3 documents.

## Generate code from a script

The generators are in the CLI package:

```js
import { execFileSync } from 'node:child_process';

execFileSync('npx', ['@asyncapi/cli-kmp', 'generate', 'models', 'typescript', 'asyncapi.yml', '-o', 'src/models'],
  { stdio: 'inherit' });
```
