# Playgrounds

End-to-end, self-contained examples of the AsyncAPI KMP tools, one folder per stack. Each one builds and runs on its
own; none is part of the Gradle build.

| Playground | Stack | Shows |
|---|---|---|
| [spring](spring) | Spring Boot 4, Kafka (Docker), Maven | `asyncapi-maven-plugin` + [asyncapi-generator-templates/spring](../asyncapi-generator-templates/spring) set, flavors `spring-kafka` (default) and `spring-cloud-stream` (Maven profile): producer and consumer generated from one AsyncAPI 3 contract, Modelina DTOs per side; same generation via the CLI |
| [spring-avro](spring-avro) | Spring Boot 4, Kafka and Schema Registry (Docker), Maven | Avro payloads: `avro-maven-plugin` generates the classes, the generated producer and consumer import them; both flavors |

Planned: Node.js (`@asyncapi/cli-kmp`), other template sets and languages.
