# typescript-sdk: example SDK template set (G.008)

Test fixture and reference for template authors. Not a built-in set. Modeled on ZenWave `SpringCloudStreamTemplates`
(producer/consumer interfaces, implementations, headers, in-memory test doubles, models via Modelina).

**Language: TypeScript.** Plain interfaces and classes, no framework, no runtime dependency. A broker is plugged in by
implementing one interface, `Transport` (`api/transport.ts`). Output type-checks with `tsc --strict` (TypeScript 4.9).

Used by `TypeScriptSdkTemplateSetTest` (asyncapi-generator) and `TemplateCommandsTest` (asyncapi-cli). Expected
trees: `../expected/<case>/`. Extra input: `../inputs/customer-orders.yml` (tagged operations, headers, channel
parameters; no D11 corpus document tags its operations).

```sh
asyncapi generate fromTemplate asyncapi.yaml path/to/typescript-sdk -o out -p role=client -p implStub=log
```

## Generated tree

```
<Model>.ts                          Modelina models (manifest `models`, output root)
tsconfig.json                       copied verbatim (strict, noEmit)
api/transport.ts                    copied verbatim: Transport, OperationInfo, MessageHeaders, SentMessage, resolveAddress
api/index.ts                        barrel of everything below
api/operations/<operationId>.ts     OperationInfo constant per operation (id, action, channel, address, messages, reply)
api/headers/<Message>Headers.ts     header type per message with headers
api/producers.ts                    Producers + createProducers(transport)
api/<Service><Suffix>.ts            producer interface (send methods) or consumer interface (handler methods)
api/Transport<Service><Suffix>.ts   producer implementation over Transport (send, or request for request/reply)
api/InMemory<Service><Suffix>.ts    producer test double (records `sent`, answers from `replies`)
api/consumers.ts                    ConsumerHandlers + subscribeAll(transport, handlers)
api/<Service><Suffix>Adapter.ts     subscribe<Service><Suffix>(transport, handler); sends replies of request/reply
src/<Service><Suffix>Impl.ts        consumer implementation stub: yours to edit, never overwritten
```

`<Service>` = first operation tag as a type name (`customer-order` → `CustomerOrder`), else `DefaultService`.
`<Suffix>` = role × action: provider `send` → `EventsProducer`, provider `receive` → `CommandsConsumer`, client
`send` → `EventsConsumer`, client `receive` → `CommandsProducer`.

Producer methods: `operationId(payload, [params,] headers?)`; `params` only when the channel address has parameters.
They return `Promise<void>`, or `Promise<Reply>` for request/reply operations. Consumer handler methods:
`operationId(payload, headers)`, returning the reply for request/reply. Several messages on one operation → union
types (payloads and headers).

## Files

| file | what |
|---|---|
| `asyncapi-template.yaml` | manifest: options, `models`, `templates[]` (below) |
| `static/transport.ts` | transport contract + `resolveAddress`; not `.hbs` → copied as-is |
| `static/tsconfig.json` | copied as-is; lets `tsc -p out` check the tree |
| `templates/common/index.ts.hbs` | barrel; uses `matchingServices`, `isVisited`/`initVisited`, `jsonPath` |
| `templates/common/Operation.ts.hbs` | operation descriptor; used by both `producerByOperation` and `consumerByOperation`; `replyChannel`, `replyMessages`, `messageNameOf` |
| `templates/producer/producers.ts.hbs` | `producer` slot: iterates `services` |
| `templates/producer/Producer.ts.hbs` | producer interface |
| `templates/producer/TransportProducer.ts.hbs` | producer implementation |
| `templates/producer/InMemoryProducer.ts.hbs` | producer test double |
| `templates/consumer/consumers.ts.hbs` | `consumer` slot: iterates `services` |
| `templates/consumer/Consumer.ts.hbs` | consumer (handler) interface |
| `templates/consumer/ConsumerAdapter.ts.hbs` | subscribes a handler, sends replies |
| `templates/consumer/ConsumerImpl.ts.hbs` | user-editable stub (`overwrite: false`) |
| `templates/message/Headers.ts.hbs` | header type; `ts-type` partial per header property |
| `partials/header.hbs` | first line of every generated file (`@root` options and document) |
| `partials/header-editable.hbs` | first line of the user-editable file |
| `partials/message-imports.hbs` | model + header imports of `messages`; `api=` = path to `api/` from the file |
| `partials/payload-type.hbs` | `typeName` of each message, joined with ` \| ` (`unknown` without payload) |
| `partials/headers-type.hbs` | `<Message>Headers` or `MessageHeaders`, joined with ` \| ` |
| `partials/params-arg.hbs` | `params: { 'name': string }, ` from the channel parameters |
| `partials/producer-signature.hbs`, `partials/consumer-signature.hbs` | method signatures shared by interface and implementations |
| `partials/ts-type.hbs` | JSON Schema `type` → TypeScript type (headers) |

## Manifest entries (slot → target)

| slot | template | target | notes |
|---|---|---|---|
| `common` | `static/transport.ts` | `api/transport.ts` | verbatim copy |
| `common` | `static/tsconfig.json` | `tsconfig.json` | verbatim copy |
| `common` | `index.ts.hbs` | `api/index.ts` | |
| `producer` | `producers.ts.hbs` | `api/producers.ts` | once, only if a producer service exists |
| `producerByService` | `Producer.ts.hbs` | `api/{{serviceName}}{{serviceSuffix}}.ts` | |
| `producerByService` | `TransportProducer.ts.hbs` | `api/Transport{{serviceName}}{{serviceSuffix}}.ts` | |
| `producerByService` | `InMemoryProducer.ts.hbs` | `api/InMemory{{serviceName}}{{serviceSuffix}}.ts` | `when: "{{inMemory}}"` |
| `producerByOperation` | `Operation.ts.hbs` | `api/operations/{{operationId}}.ts` | |
| `consumer` | `consumers.ts.hbs` | `api/consumers.ts` | once, only if a consumer service exists |
| `consumerByService` | `Consumer.ts.hbs` | `api/{{serviceName}}{{serviceSuffix}}.ts` | |
| `consumerByService` | `ConsumerAdapter.ts.hbs` | `api/{{serviceName}}{{serviceSuffix}}Adapter.ts` | |
| `consumerByService` | `ConsumerImpl.ts.hbs` | `src/{{serviceName}}{{serviceSuffix}}Impl.ts` | `overwrite: false` |
| `consumerByOperation` | `Operation.ts.hbs` | `api/operations/{{operationId}}.ts` | |
| `byMessage` | `Headers.ts.hbs` | `api/headers/{{pascalCase (messageNameOf message)}}Headers.ts` | `when: "{{#if message.headers.properties}}true{{/if}}"`; all messages, or only the selected operations' ones with operation filters |

Slot context keys: `docs/template-helpers.md` and `SlotWalker`. Every template also sees the options, `options`,
`asyncapi` and `role` at the root (`@root.x` inside `#each`).

## Options

| option | type | default | effect |
|---|---|---|---|
| `role` | built-in enum | `provider` | `client` swaps producers and consumers |
| `operationIds`, `excludeOperationIds`, `bindingTypes` | built-in, comma-separated | – | select operations (services, operation files, index) |
| `sdkName` | string | `AsyncAPI SDK` | header comment |
| `docComments` | boolean | `true` | JSDoc from summaries / header descriptions |
| `inMemory` | boolean | `true` | in-memory producer test doubles (`when`) |
| `requestTimeoutMs` | number | `30000` | default reply timeout of request/reply producers |
| `implStub` | enum `throw`/`log` | `throw` | body of the user-editable consumer methods |

## Models

`models` runs Modelina TypeScript with `modelType: interface`, `enumType: union`, `exportType: named`. Files land at
the output root (no manifest key for a models directory, OQ27(7)), so `api/` and `src/` files import `../<Type>`.
Templates name a payload type with `typeName message`: the exact name Modelina emits for that payload, so imports
always match a generated file (the tests check every relative import).

## Notes for template authors

- **Escaping (OQ27(9))**: `{{ }}` HTML-escapes only in HTML targets (`.html`, `.htm`, `.xhtml`); `.ts` targets are
  unescaped, so `{{ }}` and `{{{ }}}` are the same here (this set keeps triple-stash). Text is inserted raw: a `'` in an address or `*/` in a summary would break the generated code (no
  string-escaping helper yet).
- **Imports**: `{{#imports}}...{{/imports}}` keeps unique non-empty lines and drops the trailing newline: leave two
  line breaks after `{{/imports}}` for one blank line.
- **Partials**: hash arguments extend the current context (`{{> payload-type messages=(operationMessages this)}}`);
  inside `#each` of the partial `../x` reaches them. Inline partials must not end with a newline.
- **Header types** are type aliases, not interfaces, so they are assignable to `Record<string, unknown>`.
- `byMessage` covers every message of the document; with `operationIds`/`excludeOperationIds`/`bindingTypes` only the messages (and reply messages) of the selected operations.

## Type-checking a generated tree

`tsconfig.json` is part of the output. With TypeScript installed (e.g. the oracle's `testing/oracle/.modelina/node_modules`):

```sh
for d in asyncapi-generator/src/commonTest/resources/template-sets/expected/*/; do
  node testing/oracle/.modelina/node_modules/typescript/bin/tsc -p "$d/tsconfig.json" || echo "FAILED: $d"
done
```

All expected trees pass with TypeScript 4.9.5.
