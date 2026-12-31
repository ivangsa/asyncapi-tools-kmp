# Maven

`com.asyncapi.kmp:asyncapi-maven-plugin` generates code during `generate-sources` and adds it to the compilation. Java
17+, Maven 3.9+. Every parameter: [asyncapi-maven-plugin](../../asyncapi-maven-plugin/README.md). Working projects:
[playground/spring](../../playground/spring) (JSON) and [playground/spring-avro](../../playground/spring-avro) (Avro).

Not on Maven Central yet: run `./gradlew publishToMavenLocal` in this repository and use version `1.0.0-SNAPSHOT`.

## Only the models

```xml
<plugin>
  <groupId>com.asyncapi.kmp</groupId>
  <artifactId>asyncapi-maven-plugin</artifactId>
  <version>${asyncapi-tools.version}</version>
  <executions>
    <execution>
      <goals><goal>models</goal></goals>
      <configuration>
        <inputSpec>src/main/asyncapi/asyncapi.yml</inputSpec>
        <models>
          <language>java</language>
          <packageName>com.example.model</packageName>
        </models>
      </configuration>
    </execution>
  </executions>
</plugin>
```

Other languages work the same way, but their files are not Java sources. For [Blood](blood.md):

```xml
<configuration>
  <inputSpec>src/main/asyncapi/asyncapi.yml</inputSpec>
  <outputDirectory>${project.basedir}/src/events</outputDirectory>
  <addCompileSourceRoot>false</addCompileSourceRoot>
  <models>
    <language>blood</language>
    <namespace>events</namespace>
  </models>
</configuration>
```

## Spring producers and consumers

```xml
<plugin>
  <groupId>com.asyncapi.kmp</groupId>
  <artifactId>asyncapi-maven-plugin</artifactId>
  <version>${asyncapi-tools.version}</version>
  <executions>
    <execution>
      <goals><goal>generate</goal></goals>
      <configuration>
        <inputSpec>src/main/asyncapi/asyncapi.yml</inputSpec>
        <templateSet>git+https://github.com/asyncapi/asyncapi-tools-kmp.git#main:asyncapi-generator-templates/spring</templateSet>
        <trustTemplateScripts>true</trustTemplateScripts>
        <options>
          <role>provider</role>
          <producerApiPackage>com.example.orders.events</producerApiPackage>
          <modelPackage>com.example.orders.events.model</modelPackage>
        </options>
      </configuration>
    </execution>
  </executions>
</plugin>
```

What the options mean and what comes out: [spring template set](../../asyncapi-generator-templates/spring/README.md).
For reproducible builds use a tag instead of `#main`, or a copy of the set in a directory or a jar (`classpath:`).

## Avro payloads

Let `avro-maven-plugin` generate the classes from the same `.avsc` files the document references, and leave out
`modelPackage`: the generated producers and consumers import the classes by the namespace of each record.

## When something does not regenerate

The goal is skipped when neither the document nor the configuration changed. Files behind a `$ref` and the template set
are not checked: run `mvn clean` after changing only those.
