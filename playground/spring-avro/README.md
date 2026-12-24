# Playground: AsyncAPI and Avro with Spring

Like [playground/spring](../spring), with Avro payloads and a Schema Registry. Two generators read the same `.avsc` files:

| plugin | input | output |
|---|---|---|
| `avro-maven-plugin` | [apis/avro](apis/avro) | payload classes, in the namespace of each record |
| `asyncapi-maven-plugin` | [apis/asyncapi.yml](apis/asyncapi.yml), which references them | producer, consumer and the interface to implement |

There is no `modelPackage`: the generated code imports the Avro classes. Hand-written:
[ShoppingCartController](src/main/java/io/example/playground/ShoppingCartController.java) (calls the producer) and
[ShoppingCartConsumerService](src/main/java/io/example/playground/ShoppingCartConsumerService.java) (implements the consumer).

## Run

JDK 21+, Maven 3.9+, Docker. First `./gradlew publishToMavenLocal` in the root of the repository (the plugin is not
released yet).

```bash
cd playground/spring-avro
docker compose up -d                         # Kafka on 9092, Schema Registry on 8081
mvn spring-boot:run                          # Spring Kafka
mvn spring-boot:run -Pspring-cloud-stream    # or Spring Cloud Stream
```

```bash
curl -X POST localhost:8080/carts/c-1
curl -X POST localhost:8080/carts/c-1/items -H 'Content-Type: application/json' -d '{"sku":"book","quantity":2,"price":9.5}'
curl localhost:8081/subjects
```

```
ShoppingCartCreated received: customerId=c-1 source=playground
ShoppingCartItemAdded received: customerId=c-1 item={"sku": "book", "quantity": 2, "unitPrice": {"amount": 9.5, "currency": "EUR"}}
```

Stop: `Ctrl+C`, `docker compose down`.

## What to look at in the configuration

- [application.yml](src/main/resources/application.yml): one topic carries two record types, so each gets its own subject
  (`TopicRecordNameStrategy`); `specific.avro.reader` returns the generated classes instead of `GenericRecord`.
- [application-spring-cloud-stream.yml](src/main/resources/application-spring-cloud-stream.yml): native encoding, so that
  the Avro serializers are used instead of Spring's converters.
- [pom.xml](pom.xml): `io.confluent:kafka-avro-serializer` comes from Confluent's Maven repository, not from Central.
