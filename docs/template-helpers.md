# Template helpers (G.005)

Built-in Handlebars helpers of every template set (D35, D37). Source: `AsyncApiHelpers` in `asyncapi-generator`. Registered by `TemplateGenerator` on every run, before extra `HelperLibrary` instances (user code). Script helpers (`helpers/*.js`, G.012, contract in `docs/porting/rules/generator.md`) may not reuse a built-in or Handlebars core name (`TEMPLATE_SCRIPT_HELPER_CLASH`).

## Conventions
- Arguments are map-contract values (maps, lists, primitives). Document nodes are compared by identity.
- Missing / null / wrong-kind argument: empty result (text, list) or `false`; helpers never throw (except `mdFrontMatter` given a path).
- A missing path (`{{or missing}}`) is null for `eq`/`neq` and false for the truth helpers.
- Examples use `streetlights-kafka.yml` (`asyncapi` = the document).
- `{{ }}` HTML-escapes; use `{{{ }}}` for code.
- Helper names never equal slot context keys (`operationRoleType`, `serviceName`, `operation`, ...): a helper would shadow the key. A set option named like a helper is shadowed by the helper.
- Slot context keys never reuse option names (they sit above the options): a service's / channel's operation ids are `serviceOperationIds` / `channelOperationIds`, so `operationIds` is always the filter option. A manifest option named like a context key (`asyncapi`, `options`, `role`, any slot key; `TemplateSetManifest.RESERVED_OPTION_NAMES`) is a manifest error.
- Operation arguments accept an operation node or an operation id string; channel arguments a channel node or channel key.

## Casing (ZenWave `NamingUtils`)
| helper | params | example | result |
|---|---|---|---|
| `pascalCase` | text | `{{pascalCase 'customer-order'}}` | `CustomerOrder` (split on whitespace, `.`, `-`; all-caps word lowered; leading digits removed: `2Orders` -> `Orders`) |
| `instanceName` | text | `{{instanceName 'tratra-tratra'}}` | `tratraTratra` |
| `uncapitalize` | text | `{{uncapitalize 'FooBar'}}` | `fooBar` |
| `kebabCase` | text | `{{kebabCase 'someCamelCase'}}` | `some-camel-case` |
| `snakeCase` | text | `{{snakeCase 'someCamelCase'}}` | `some_camel_case` |
| `dotPath` | text | `{{dotPath 'io.example.api'}}` | `io/example/api` |

## JSONPath
| helper | params | example | result |
|---|---|---|---|
| `jsonPath` | source, path parts (joined), `default=` | `{{jsonPath asyncapi 'info.title'}}` | `Streetlights Kafka API`; with `default='x'` when absent: `x` |

## Text and logic
| helper | params | example | result |
|---|---|---|---|
| `concat` | values... | `{{concat 'a' 'b'}}` | `ab` |
| `path` | values... | `{{path 'a' '/b'}}` | `a/b` (slashes collapsed) |
| `eq` / `neq` | a, b | `{{eq 'a' 'a'}}` | `true` (text equality; maps/lists by identity) |
| `startsWith` / `endsWith` | text, part | `{{startsWith 'abc' 'ab'}}` | `true` |
| `contains` | text, part, `ignoreCase=` | `{{contains 'ABC' 'b' ignoreCase=true}}` | `true` |
| `ifTruthy` | cond, then, else | `{{ifTruthy 'x' 'yes' 'no'}}` | `yes` |
| `isTruthy` / `isFalsy` | value | `{{isFalsy ''}}` | `true` (null, blank, `false` are false) |
| `not` | value | `{{not 'false'}}` | `true` |
| `or` / `and` | values... | `{{or 'false' 'x'}}` | `true` |
| `size` | list, map or text | `{{size (jsonPath asyncapi 'operations.*')}}` | `4` |
| `indent` | text, `spaces=` | `{{indent 'a' spaces=2}}` | `  a` |
| `assign` | name, value (or block) | `{{assign 'x' 'hi'}}{{x}}` | `hi` (stored on the root context) |
| `joinWithTemplate` | block; list or map, `delimiter=`, `removeDuplicates=` | `{{#joinWithTemplate xs delimiter=', '}}{{this}}{{/joinWithTemplate}}` | `1, 2` |

## Imports
| helper | params | example | result |
|---|---|---|---|
| `import` | lines... | `{{import 'import a;'}}` | nothing; line recorded on the root context (deduplicated) |
| `imports` | optional block | `{{imports}}` | recorded lines, one per line; with a block: unique non-empty lines of the rendered block |

## Visited tracking
| helper | params | example | result |
|---|---|---|---|
| `initVisited` | key | `{{initVisited 'k'}}` | nothing; resets list `k` |
| `isVisited` | key, value, `register=` | `{{isVisited 'k' 'a' register=true}}` | `false` first, `true` after (values by identity for nodes) |

## Modelina names
`modelName` = input model name (first non-empty of `title`, `$id`, `x-parser-schema-id`; `<anonymous-schema-N>` -> `anonymous_schema_N`). `typeName` = type the set's `models` generator emits; without `models`, language-neutral Pascal name. A message argument unwraps to its payload. For an Avro payload both are the simple name of the Avro type (its class comes from the Avro tooling), unless `models` sets `processor.avro`.
| helper | params | example | result |
|---|---|---|---|
| `modelName` | schema or message | `{{modelName s}}` | `order event` |
| `typeName` | schema or message | `{{typeName s}}` | `OrderEvent` |
| `schemaId` | schema | `{{schemaId s}}` | `$id` / `x-parser-schema-id` |

## Example values (`sampleOf`, D39)
Port of openapi-sampler 1.3.1 (`com.asyncapi.kmp.generator.sampler`; goldens `testing/oracle/sampler`). Example payload of a schema from `const`, first `examples`/`enum`, `default`, else by type/format (deterministic: `'string'`, `0`, `true`, `user@example.com`, `2019-08-24T14:15:22Z`, hashed uuid), `allOf` merged, first `oneOf`/`anyOf` member merged into the parent, cycles cut by identity and depth.
| helper | params | example | result |
|---|---|---|---|
| `sampleOf` | schema or message (payload), `skipNonRequired=`, `skipReadOnly=`, `skipWriteOnly=`, `maxSampleDepth=` (15) | `{{#with (sampleOf s)}}{{name}}{{/with}}` | the sample: map, list or primitive; empty for a missing/non-schema argument or an unresolvable `$ref` |

## Markdown (G.010)
Port of markdown-template 2.0.0 components (`com.asyncapi.kmp.generator.markdown`; built-in set `markdown`; goldens `testing/oracle/markdown`). Each returns markdown text (use `{{{ }}}`; `}~}}` strips the following newline) or a value for `#each`/`#if`. Nodes are resolved AsyncAPI 3 nodes.
| helper | params | result |
|---|---|---|
| `mdSchema` | schema, `name=`, `hideTitle=` | schema table (`Schema.js`: rows, constraints, values, notes) |
| `mdBindings` / `mdExtensions` / `mdTags` | node, header | bindings / `x-*` extensions / tags section |
| `mdServerVariables` / `mdServerUrl` | server | URL variables table / `protocol://host/path` |
| `mdSecurity` | security list, `protocol=`, `header=` (`Security`) | security requirements section |
| `mdParameters` | channel | parameters table |
| `mdOperationType` | operation, `upper=` | `send`, `receive`, `request` or `reply` |
| `mdOperationMessages` / `mdReplyMessages` | operation | list of `{message, messageId, headerName}` |
| `mdMessagesIntro` | operation, `reply=` | "one of the following messages" line when > 1 message |
| `mdChannelOperations` | channel | list of `{operation, operationId}` |
| `mdServerLinks` | operation | links to the operation's servers |
| `mdExamples` | message, `'headers'` or `'payload'` | example blocks (`examples`, else `sampleOf`) |
| `mdFrontMatter` | parsed front matter, info, version | YAML front matter (`{{title}}`/`{{version}}` replaced; yaml 1.10 style) |
| `mdSlug` | text | heading anchor (`Hello World` → `hello-world`) |
| `mdText` | node, key (or value) | JS text of the value (`null`, `undefined`, numbers as JS) |
| `mdTrim` / `mdContentType` | text / message | trimmed text / message or default content type |

## Semantics (`AsyncApiSemantics`)
| helper | params | result |
|---|---|---|
| `operationMessages` | operation | messages of the operation (channel messages when it lists none) |
| `replyMessages` | operation | reply messages |
| `operationReply` / `replyChannel` | operation | reply node / reply channel |
| `channelMessages` | channel | channel messages |
| `operationChannel` | operation | channel node |
| `operationService` | operation | service name (first tag, else channel/operation based) |
| `roleTypeOf` | operation, role? | `EVENT_PRODUCER`, ... or empty (role defaults to the `role` option) |
| `operationIdOf` / `channelIdOf` | node | id |
| `messageNameOf` | message | `name`, else `x-parser-message-name` |
| `matchingServices` | role? | list of service contexts (`serviceName`, `operationRoleType`, `serviceSuffix`, `isProducer`, `operations`, `serviceOperationIds`), filtered by `operationIds`, `excludeOperationIds`, `bindingTypes` options |

Example: `{{#each (matchingServices 'provider')}}{{serviceName}} {{/each}}`.

## Dropped ZenWave helpers
Java/Spring specific: `javaType`, `javaTypeSimpleName`, `schemaName` (`x--java*` extensions), `populateProperty`, Java package/import/annotation helpers, `javaIdentifier`/`asJavaTypeName` variants, Spring/Kafka-specific helpers. Per-language naming comes from Modelina (`typeName`).
