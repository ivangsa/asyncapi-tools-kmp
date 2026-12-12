# spring-kafka: example template set

Port of ZenWave SDK asyncapi-generator `templates=SpringKafka` (`SpringKafkaTemplates`) to asyncapi-generator (D36).
Example, not built-in: load it as a directory. AsyncAPI 3.x only.

Generates Spring Kafka producers (interface, `KafkaTemplate` or Spring Modulith outbox implementation, in-memory test
double + context), `@KafkaListener` consumers with business interfaces per channel, and Java models (Modelina).

```sh
asyncapi generate fromTemplate asyncapi.yml templates/spring-kafka -o out \
  -p modelPackage=io.example.api.model \
  -p producerApiPackage=io.example.api.producer \
  -p consumerApiPackage=io.example.api.consumer \
  -p role=provider
```

Tested by `SpringKafkaTemplateSetTest` (asyncapi-generator): ZenWave's `asyncapi-v3.yml` (copied to
`asyncapi-generator/src/commonTest/resources/spring-kafka/`), cases `provider`, `client`, `client-options`, expected
trees under `expected/<case>`. Generated code compiles with javac against spring-kafka 4.0 / Spring 7 (manual check).

## Options

Same names and defaults as ZenWave `AsyncAPIGenerator`, plus the built-ins `role`, `operationIds`,
`excludeOperationIds`, `bindingTypes`.

| option | default | |
|---|---|---|
| `modelPackage` | required | |
| `producerApiPackage`, `consumerApiPackage` | required when the role generates producers / consumers | checked by the `requiredOption` helper in `target`s; no `apiPackage` fallback (see below) |
| `style` | `imperative` | only value (ZenWave's is fixed too) |
| `transactionalOutbox` | `none` | `none` (KafkaTemplate) or `modulith` (ApplicationEventPublisher) |
| `exposeMessage`, `useEnterpriseEnvelope` | `false` | |
| `envelopeJavaTypeExtensionName` | `x-envelope-java-type` | |
| `methodAndMessageSeparator` | `$` | |
| `componentPrefix`, `componentSuffix`, `consumerPrefix` | empty | |
| `consumerSuffix` | `Consumer` | |
| `consumerServicePrefix`, `consumerServiceSuffix` | `I`, `ConsumerService` | |
| `runtimeHeadersProperty` | `x-runtime-expression` | |
| `generatedAnnotationClass` | none | |

## Files

Template paths mirror ZenWave's resources (`kafka/...`, `shared/...`); ZenWave's partials (`shared/common/Headers`,
`shared/producer/partials/*`) are in `partials/`. Option-dependent paths (`outbox/{{transactionalOutbox}}`,
`consumer/{{style}}`) are separate `templates[]` entries with `when`.

| slot | template | target |
|---|---|---|
| `producer` | `shared/producer/mocks/EventsProducerInMemoryContext` | `src/test/java/<producerApiPackage>/EventsProducerInMemoryContext.java` |
| `producerByService` | `shared/producer/IProducer` | `src/main/java/<producerApiPackage>/<Service><Suffix>.java` |
| `producerByService` | `kafka/producer/outbox/none/Producer` (`transactionalOutbox=none`) | `.../Default<Service><Suffix>.java` (`<Service><Suffix>Impl.java` when `<Service>` starts with `Default`) |
| `producerByService` | `shared/producer/outbox/modulith/Producer` (`transactionalOutbox=modulith`) | same as above |
| `producerByService` | `shared/producer/mocks/InMemoryEventsProducer` | `src/test/java/<producerApiPackage>/InMemory<Service><Suffix>.java` |
| `consumerByChannel` | `shared/consumer/imperative/IServiceByChannel` | `src/main/java/<consumerApiPackage>/I<Channel>ConsumerService.java` |
| `consumerByChannel` | `kafka/consumer/imperative/Consumer` | `src/main/java/<consumerApiPackage>/<Channel>Consumer.java` |
| models | Modelina java, `collectionType: List`, `description` preset | `src/main/java/<modelPackage>/` |

Script helpers (`helpers/*.js`, contract in `porting/rules/generator.md`): `naming.js` = `camelCase`, `capitalize`,
`lower`, `partial`, `producerInterfaceName`, `producerClassName`, `producerInMemoryName`, `consumerName`,
`consumerServiceInterfaceName`, `consumerServiceName`, `testDoubleName`; `spring-kafka.js` = `hasEnterpriseEnvelope`,
`methodSuffix`, `hasRuntimeHeaders`, `runtimeHeadersMap`, `canGenerateKafkaKeySetter`, `hasStringKafkaKeyExpression`,
`propertyType`, `headerPropertyTypeImports`, `channelNames`, `requiredOption`. Built-ins replace ZenWave's `asInstanceName` (`instanceName`),
`asPackageFolder` (`dotPath`), `kebabCase`, `eq`, `ifTruthy`, `assign`, `initVisited`/`isVisited`,
`operationMessages`.

## Adaptations vs ZenWave templates

- **Context**: the resolved document has no ZenWave `x--` extensions. `message.x--javaType`/`x--javaTypeSimpleName` →
  `typeName message` (Modelina's class name); `operation.operationId` → `operationIdOf operation`;
  `operation.x--channel` → `channelIdOf (operationChannel operation)`; `operationMessages` takes the operation.
  `services` (producer slot) is a list: `@key` → `service.serviceName`.
- **Handlebars.js vs handlebars.java** (the set runs on `handlebars-kmp` = handlebars.js semantics):
  - parent-context lookup: manifest `handlebars: {compat: true}`, so option/slot keys read inside `#each`/partials
    need no `@root.`/`../` (as in ZenWave);
  - partials do not see block params: `message=message` is passed to `Headers` and `prepare-headers`;
  - standalone lines are stripped (handlebars.java `prettyPrint=false` keeps them): `{{~#if}}`/`{{~/if}}`-style tags
    alone on a line lost their `~` (otherwise they would join lines). Output differs from ZenWave in blank lines only.
    `ignoreStandalone: true` with ZenWave's `~` placement was tried: `~` also eats blank lines before a tag, so output
    changed in many places; not used.
- **Script helpers**: `channelNames` returns the operations' channel ids in first-use order (ZenWave: `HashSet`
  order); script helpers cannot call built-ins, so `methodSuffix` gets the type as hash `type=(typeName message)`.
- **Dynamic partials**: `{{> (partial '../../partials/x')}}` kept; the `partial` script helper maps the path to the
  partial name.
- **Deterministic**: `@jakarta.annotation.Generated(value = "asyncapi-generator:spring-kafka")`, no `date`.
- Dropped: the dead `includeApplicationEventListener` block of `Consumer` (option commented out in ZenWave; it needs
  `messageType`, which needs `x--javaType`).
- Fixed: `IServiceByChannel` imports header property types (`headerPropertyTypeImports messages`); ZenWave's
  client-side consumer interface does not compile when headers use `date`/`date-time`/`number`.
- Changed: producer implementation of an untagged document (service `DefaultService`) is
  `DefaultServiceEventsProducerImpl` (ZenWave: `DefaultDefaultServiceEventsProducer`).
- Changed: `producerApiPackage`/`consumerApiPackage` are required only when the role generates that side (ZenWave
  defaults them to `apiPackage`).
- Not supported: `apiPackage` fallback (ZenWave defaults `producerApiPackage`/`consumerApiPackage` to
  `{{apiPackage}}`; manifest defaults are not expressions), `modelNamePrefix`/`modelNameSuffix`, Avro / jsonSchema
  `javaType` payloads (Modelina names models), `skipFormatting` (no Java formatter).

## Remaining differences vs ZenWave output

Compared with ZenWave SDK 2.11.0-SNAPSHOT (`templates=SpringKafka skipFormatting=true`) on `asyncapi-v3.yml`,
`role=provider|client`, default options and the `client-options` set, ignoring blank lines and indentation: only the
`@Generated` line differs, plus the `IServiceByChannel` import fix and the `...Impl` class name above. Models differ
(Modelina vs jsonschema2pojo): Modelina also emits `CustomerEventsChannel` (the channel's message union).
