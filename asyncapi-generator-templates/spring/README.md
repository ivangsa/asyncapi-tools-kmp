# java: example template set

Java producers and consumers for Spring messaging, plus Java models (Modelina). Port of ZenWave SDK
asyncapi-generator `templates=SpringKafka` / `templates=SpringCloudStream` to asyncapi-generator (D36).
Example, not built-in: load it as a directory. AsyncAPI 3.x only.

Generates, per **Service** (operations grouped by tag) and per channel:

- producer interface (`IProducer`) with typed `<Message>Headers`, its implementation (flavor or Spring Modulith outbox),
  in-memory test double + context (`src/test/java`);
- consumer business interface per channel (`IServiceByChannel`) and the flavor consumer calling it;
- Modelina Java models (`modelPackage`).

```sh
asyncapi generate fromTemplate asyncapi.yml asyncapi-generator-templates/spring -o out \
  -p modelPackage=io.example.api.model \
  -p producerApiPackage=io.example.api.producer \
  -p consumerApiPackage=io.example.api.consumer \
  -p role=provider \
  -p flavor=spring-cloud-stream     # default: spring-kafka
```

## Layout

Template paths mirror the output. Common (flavor-independent) templates sit directly under `producer/` / `consumer/`;
framework implementations sit under a folder named after the flavor, selected by the manifest path expression
`src/main/java/<side>/{{flavor}}/...` (template path expressions, `docs/porting/rules/generator.md`).

```
asyncapi-template.yaml
src/main/java/producer/IProducer.java.hbs                    common: producer interface + <Message>Headers
src/main/java/producer/spring-kafka/Producer.java.hbs        flavor: KafkaTemplate
src/main/java/producer/spring-cloud-stream/Producer.java.hbs flavor: StreamBridge
src/main/java/producer/outbox/modulith/Producer.java.hbs     common: ApplicationEventPublisher (transactionalOutbox=modulith)
src/main/java/consumer/IServiceByChannel.java.hbs            common: business interface per channel
src/main/java/consumer/spring-kafka/Consumer.java.hbs        flavor: @KafkaListener
src/main/java/consumer/spring-cloud-stream/Consumer.java.hbs flavor: functional Consumer<Message<T>> bean
src/test/java/producer/InMemoryEventsProducer.java.hbs       common: in-memory producer test double
src/test/java/producer/EventsProducerInMemoryContext.java.hbs common: test doubles of all services
partials/   Headers, prepare-headers, runtime-headers, wrapNullPayload
helpers/    naming.js, java.js (script helpers)
```

A new flavor = `producer/<flavor>/Producer.java.hbs` + `consumer/<flavor>/Consumer.java.hbs` + its value in the
`flavor` enum.

| slot | template | target |
|---|---|---|
| `producerByService` | `producer/IProducer` | `src/main/java/<producerApiPackage>/<Service><Suffix>.java` |
| `producerByService` | `producer/{{flavor}}/Producer` (`transactionalOutbox=none`) | `.../Default<Service><Suffix>.java` (`<Service><Suffix>Impl.java` when `<Service>` starts with `Default`) |
| `producerByService` | `producer/outbox/modulith/Producer` (`transactionalOutbox=modulith`) | same as above |
| `producerByService` | `src/test/.../InMemoryEventsProducer` | `src/test/java/<producerApiPackage>/InMemory<Service><Suffix>.java` |
| `producer` | `src/test/.../EventsProducerInMemoryContext` | `src/test/java/<producerApiPackage>/EventsProducerInMemoryContext.java` |
| `consumerByChannel` | `consumer/IServiceByChannel` | `src/main/java/<consumerApiPackage>/I<Channel>ConsumerService.java` |
| `consumerByChannel` | `consumer/{{flavor}}/Consumer` | `src/main/java/<consumerApiPackage>/<Channel>Consumer.java` |
| models | Modelina java, `collectionType: List`, `description` preset | `src/main/java/<modelPackage>/` |

## Options

Same names and defaults as ZenWave `AsyncAPIGenerator`, plus `flavor` and the built-ins `role`, `operationIds`,
`excludeOperationIds`, `bindingTypes`.

| option | default | |
|---|---|---|
| `flavor` | `spring-kafka` | `spring-kafka` or `spring-cloud-stream` (ZenWave `templates=SpringKafka\|SpringCloudStream`, default `SpringCloudStream`) |
| `modelPackage` | required | |
| `producerApiPackage`, `consumerApiPackage` | required when the role generates producers / consumers | checked by the `requiredOption` helper in `target`s; no `apiPackage` fallback |
| `transactionalOutbox` | `none` | `none` (flavor producer) or `modulith` (ApplicationEventPublisher, any flavor) |
| `exposeMessage`, `useEnterpriseEnvelope` | `false` | |
| `envelopeJavaTypeExtensionName` | `x-envelope-java-type` | |
| `methodAndMessageSeparator` | `$` | |
| `componentPrefix`, `componentSuffix`, `consumerPrefix` | empty | |
| `consumerSuffix` | `Consumer` | |
| `consumerServicePrefix`, `consumerServiceSuffix` | `I`, `ConsumerService` | |
| `runtimeHeadersProperty` | `x-runtime-expression` | |
| `generatedAnnotationClass` | none | |

Flavor configuration keys of the generated code: spring-kafka `app.kafka.topics.<prefix><channel>.topic|timeout|enabled|groupId|containerFactory|dead-letter-queue-error-map`;
spring-cloud-stream bindings `<prefix><channel><suffix>-out` (producer, `StreamBridge`), function bean
`<prefix><channel>` (consumer, binding `<prefix><channel>-in-0`, `...dead-letter-queue-error-map`).

## Tests

`SpringTemplateSetTest` (asyncapi-generator): ZenWave's `asyncapi-v3.yml` (copied to
`asyncapi-generator/src/commonTest/resources/spring/`), flavors `spring-kafka`, `spring-cloud-stream` × cases `provider`,
`client`, `client-options` (exposeMessage, modulith outbox, envelope, prefixes, generated annotation); expected trees
under `expected/<flavor>/<case>`. Generated code compiles with javac against Spring Boot 4.2 (spring-kafka 4.2,
spring-cloud-stream 5.0.5) (manual check).

## Adaptations vs ZenWave templates

- **Context**: the resolved document has no ZenWave `x--` extensions. `message.x--javaType`/`x--javaTypeSimpleName` →
  `typeName message` (Modelina's class name); `operation.operationId` → `operationIdOf operation`;
  `operation.x--channel` → `channelIdOf (operationChannel operation)`; `operationMessages` takes the operation.
  `services` (producer slot) is a list: `@key` → `service.serviceName`.
- **Handlebars.js vs handlebars.java** (`handlebars-kmp` = handlebars.js semantics):
  - parent-context lookup: manifest `handlebars: {compat: true}`, so option/slot keys read inside `#each`/partials
    need no `@root.`/`../` (as in ZenWave);
  - partials do not see block params: `message=message` is passed to `Headers` and `prepare-headers`;
  - whitespace: no `~` marks; Handlebars' standalone-line stripping does the layout (`ignoreStandalone` off). Optional
    sections carry their own leading blank line, so output has no doubled blank lines. Output differs from ZenWave in
    blank lines/indentation only (and the generated annotation is on its own line).
- **Static partial names** (`{{> prepare-headers}}`) instead of ZenWave's relative dynamic partial paths.
- **Script helpers**: `channelNames` returns the operations' channel ids in first-use order (ZenWave: `HashSet`
  order); script helpers cannot call built-ins, so `methodSuffix` gets the type as hash `type=(typeName message)` and
  `messageType` (SCS consumer payload type) the single message type as `single=(typeName (singleMessage operations))`.
- **Visited keys**: `isVisited (concat 'consumer:' channelName) ...` instead of `initVisited` + a shared key (an
  `initVisited` line would leave a blank line).
- **Deterministic**: `@jakarta.annotation.Generated(value = "asyncapi-generator:spring")`, no `date`.
- Dropped: option `style` (ZenWave's is fixed to `imperative`); the dead `includeApplicationEventListener` block of the
  consumers (option commented out in ZenWave).
- Fixed: `IServiceByChannel` imports header property types (`headerPropertyTypeImports messages`); ZenWave's
  client-side consumer interface does not compile when headers use `date`/`date-time`/`number`. SCS consumer DLQ
  header `x-exception-stacktrace` (ZenWave: `"x-exception-stacktrace "`, trailing space).
- Changed: producer implementation of an untagged document (service `DefaultService`) is
  `DefaultServiceEventsProducerImpl` (ZenWave: `DefaultDefaultServiceEventsProducer`).
- Changed: `producerApiPackage`/`consumerApiPackage` are required only when the role generates that side.
- Not supported: `apiPackage` fallback (manifest defaults are not expressions), `modelNamePrefix`/`modelNameSuffix`,
  Avro / jsonSchema `javaType` payloads (Modelina names models), `skipFormatting` (no Java formatter).

Script helpers (`helpers/*.js`, contract in `docs/porting/rules/generator.md`): `naming.js` = `camelCase`, `capitalize`,
`lower`, `producerInterfaceName`, `producerClassName`, `producerInMemoryName`, `consumerName`,
`consumerServiceInterfaceName`, `consumerServiceName`, `testDoubleName`; `java.js` = `requiredOption`,
`hasEnterpriseEnvelope`, `singleMessage`, `messageType`, `methodSuffix`, `hasRuntimeHeaders`, `runtimeHeadersMap`,
`canGenerateKafkaKeySetter`, `hasStringKafkaKeyExpression`, `propertyType`, `headerPropertyTypeImports`,
`channelNames`. Built-ins replace ZenWave's `asInstanceName` (`instanceName`), `asPackageFolder` (`dotPath`),
`kebabCase`, `eq`, `ifTruthy`, `concat`, `isVisited`, `operationMessages`.

## Remaining differences vs ZenWave output

Compared with ZenWave SDK 2.11.0-SNAPSHOT (`skipFormatting=true`), `templates=SpringKafka` and
`templates=SpringCloudStream`, on `asyncapi-v3.yml`, `role=provider|client`, default options and the `client-options`
set, ignoring whitespace/blank lines: only the `@Generated` line(s) differ, plus the fixes and the `...Impl` class name
above. Models differ (Modelina vs jsonschema2pojo): Modelina also emits `CustomerEventsChannel` (the channel's message
union).
