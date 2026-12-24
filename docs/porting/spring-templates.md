# spring template set: origin and differences

Port of ZenWave SDK asyncapi-generator `templates=SpringKafka` / `templates=SpringCloudStream` to asyncapi-generator (D36).
How to use the set: [asyncapi-generator-templates/spring](../../asyncapi-generator-templates/spring/README.md).

Option names and defaults are those of ZenWave `AsyncAPIGenerator`, plus `flavor` (ZenWave `templates=`, default
`SpringCloudStream` there) and the built-ins `role`, `operationIds`, `excludeOperationIds`, `bindingTypes`.

## Tests

`SpringTemplateSetTest` (asyncapi-generator): ZenWave's `asyncapi-v3.yml` (copied to
`asyncapi-generator/src/commonTest/resources/spring/`), flavors `spring-kafka`, `spring-cloud-stream` × cases `provider`,
`client`, `avro`, `client-options` (exposeMessage, modulith outbox, envelope, prefixes, generated annotation); expected trees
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
  jsonSchema `javaType` payloads (Modelina names models), `skipFormatting` (no Java formatter).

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
