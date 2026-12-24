# Spring template set

Generates Java producers and consumers for Spring from an AsyncAPI 3 document: you call or implement a typed interface,
the generated code deals with topics, headers, keys and dead letters. Two flavors: **Spring Kafka** and **Spring Cloud
Stream**.

Runnable projects: [playground/spring](../../playground/spring) (JSON payloads) and
[playground/spring-avro](../../playground/spring-avro) (Avro and Schema Registry).

## Quick start

```bash
asyncapi generate fromTemplate asyncapi.yml asyncapi-generator-templates/spring -o out \
  -p role=provider \
  -p producerApiPackage=com.example.orders.events \
  -p modelPackage=com.example.orders.events.model
```

With Maven, during the build: [Maven guide](../../docs/guides/maven.md).

**Which role?** The document describes one application. If you are writing that application, `role=provider`: its `send`
operations become producers and its `receive` operations consumers. If you are writing the application at the other end,
`role=client`: the same operations swap sides.

## Producing

Operations are grouped by their first tag into services (`DefaultService` without tags). For the service `Orders`:

| class | |
|---|---|
| `OrdersEventsProducer` | interface, one method per operation, with a typed `<Message>Headers` class for each message |
| `DefaultOrdersEventsProducer` | Spring component that sends (`DefaultServiceEventsProducerImpl` for `DefaultService`) |
| `InMemoryOrdersEventsProducer`, `EventsProducerInMemoryContext` | in `src/test/java`: keep what was sent, for unit tests |

```java
@Autowired OrdersEventsProducer producer;

producer.onOrderCreated(order, new OrdersEventsProducer.OrderCreatedHeaders().source("web"));
producer.onOrderCreated(order);   // no headers
```

Headers can fill themselves in. Put `x-runtime-expression` on a header, or on the Kafka key of the message:

```yaml
bindings:
  kafka:
    key: { type: string, x-runtime-expression: $message.payload#/orderId }        # JSON Pointer
headers:
  properties:
    ce-type: { type: string, x-runtime-expression: '$message.payload#{#this.getClass().getSimpleName()}' }   # Spring expression
```

With `-p transactionalOutbox=modulith` the producer publishes Spring application events instead of sending, for the
[Spring Modulith](https://docs.spring.io/spring-modulith/reference/events.html) outbox.

## Consuming

For the channel `orders`:

| class | |
|---|---|
| `IOrdersConsumerService` | interface to implement: one method per operation, and `defaultHandler` for unknown messages |
| `OrdersConsumer` | listener that receives, picks the method by payload class, and routes failures to dead letter queues |

```java
@Service
class OrdersConsumerService implements IOrdersConsumerService {
    public void onOrderCreated(OrderCreated payload, OrderCreatedHeaders headers) { ... }
}
```

Methods of an operation with several messages are told apart by the payload type. With `-p exposeMessage=true` they
receive Spring's `Message<T>` instead, and the message name is appended to the method (`onOrder$OrderCreated`).

## Payload classes

- **JSON Schema**: Modelina generates them into `modelPackage`.
- **Avro**: not generated here. Let `avro-maven-plugin` (or its Gradle equivalent) generate them from the `.avsc` files;
  the producers and consumers import each class from the namespace of its record, which is therefore required. If every
  payload is Avro, leave out `modelPackage`. Both kinds can be mixed in one document.

## Application configuration

Spring Kafka. `<channel>` is the channel's key in the document:

```yaml
app.kafka.topics:
  <channel>:
    topic: orders
    # optional: timeout (producer); enabled, groupId, containerFactory, dead-letter-queue-error-map (consumer)
spring.kafka.listener.ack-mode: manual      # the consumer acknowledges
```

Spring Cloud Stream. The producer sends to the binding `<channel>-out`; the consumer is the function `<channel>`:

```yaml
spring.cloud:
  function.definition: <channel>
  stream.bindings:
    <channel>-out:  { destination: orders }
    <channel>-in-0: { destination: orders, group: my-app }
```

When one topic carries several message types, the deserializer has to produce the right class: type mapping with Spring
Kafka's JSON serializer, a `MessageConverter` with Spring Cloud Stream, a subject per record with Avro. The playgrounds
show the three.

## Options

| option | default | |
|---|---|---|
| `role` | `provider` | `provider` or `client`, see above |
| `flavor` | `spring-kafka` | or `spring-cloud-stream` |
| `producerApiPackage` | | required if the role produces |
| `consumerApiPackage` | | required if the role consumes |
| `modelPackage` | | required unless every payload is Avro |
| `operationIds`, `excludeOperationIds`, `bindingTypes` | all | generate only some operations |
| `transactionalOutbox` | `none` | `modulith`, see [Producing](#producing) |
| `exposeMessage` | `false` | consumer methods receive `Message<T>` |
| `useEnterpriseEnvelope` | `false` | wrap and unwrap payloads in the envelope class named by the message extension below |
| `envelopeJavaTypeExtensionName` | `x-envelope-java-type` | |
| `runtimeHeadersProperty` | `x-runtime-expression` | extension read for automatic headers |
| `generatedAnnotationClass` | | extra annotation on every class, e.g. to exclude them from coverage |
| `consumerPrefix`, `consumerSuffix` | `""`, `Consumer` | name of the listener class |
| `consumerServicePrefix`, `consumerServiceSuffix` | `I`, `ConsumerService` | name of the interface to implement |
| `componentPrefix`, `componentSuffix` | `""` | added to bean names and configuration keys |
| `methodAndMessageSeparator` | `$` | see [Consuming](#consuming) |

## Changing it

Copy the folder and pass the path of your copy: everything is plain text. Templates sit under `producer/` and `consumer/`,
with one folder per flavor for the framework code; a new flavor is
`producer/<flavor>/Producer.java.hbs`, `consumer/<flavor>/Consumer.java.hbs` and a value in the `flavor` option of
[asyncapi-template.yaml](asyncapi-template.yaml). How template sets work:
[guide](../../docs/guides/template-sets.md).

Tests: `SpringTemplateSetTest` compares whole output trees with `asyncapi-generator/src/commonTest/resources/spring/expected`.
After an intended change delete the affected folder, run the test (it writes the new tree and fails), review the diff and
commit it. Origin and differences with the ZenWave SDK templates: [port notes](../../docs/porting/spring-templates.md).
