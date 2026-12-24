# asyncapi-tools-kmp

AsyncAPI tooling for Kotlin Multiplatform. One Kotlin codebase for JVM (Java/Kotlin), Node.js (KMP JS) and, later, native shared libraries for .NET and Python.

Context: [asyncapi/community#3664](https://github.com/asyncapi/community/issues/3664).

| Module | Maven (`com.asyncapi.kmp:`) | npm | What |
|---|---|---|---|
| [asyncapi-parser](asyncapi-parser) | `asyncapi-parser` | - | AsyncAPI 2.x/3.x parser, validation (parser-js parity) |
| [asyncapi-modelina](asyncapi-modelina) | `asyncapi-modelina` | - | Modelina port: models for every upstream language |
| [asyncapi-engine](asyncapi-engine) | `asyncapi-engine` | - | orchestration (input, generation steps, platform I/O) + generation API (D43) |
| [asyncapi-cli](asyncapi-cli) | `asyncapi-cli` (+ `-all.jar`) | `@asyncapi/cli-kmp` | `asyncapi` CLI (`@asyncapi/cli` 6.3.1 commands) over the engine |
| [handlebars-kmp](handlebars-kmp) | `handlebars-kmp` | - | Handlebars.js port (D37) |
| [asyncapi-tools](asyncapi-tools) | `asyncapi-tools` | - | optimize (`@asyncapi/optimizer`), diff (`@asyncapi/diff`) |
| [asyncapi-generator](asyncapi-generator) | `asyncapi-generator` | - | template-set generator (D34–D40), built-in `markdown` set |
| [asyncapi-generator-html](asyncapi-generator-html) | `asyncapi-generator-html` | - | built-in `html` set (D39; ~3 MB react-component bundle) |
| [asyncapi-maven-plugin](asyncapi-maven-plugin) | `asyncapi-maven-plugin` | - | Maven goals `models`, `generate` |
| [asyncapi-generator-templates](asyncapi-generator-templates) | - | - | template sets as plain files ([spring](asyncapi-generator-templates/spring): Spring Kafka / Spring Cloud Stream flavors) |
| [playground](playground) | - | - | end-to-end examples per stack ([spring](playground/spring): Maven plugin + CLI), not in the Gradle build |

Rules:
- `asyncapi-modelina` does not depend on `asyncapi-parser`. Both share the resolved map-of-maps contract.
- `asyncapi-engine` orchestrates parser + modelina + generator (+ `asyncapi-generator-html`); `asyncapi-cli` and `asyncapi-maven-plugin` build on it (D43).

## Usage from the command line

Same commands and flags as `@asyncapi/cli` (`asyncapi --help`). Three distributions of one CLI:

```bash
# Node.js 18+
npx @asyncapi/cli-kmp validate asyncapi.yml          # or: npm i -g @asyncapi/cli-kmp && asyncapi ...

# JVM 17+ via jbang (alias of jbang-catalog.json)
jbang asyncapi@asyncapi/asyncapi-tools-kmp generate models java asyncapi.yml -o out --packageName com.example

# JVM 17+, fat jar from the GitHub release
java -jar asyncapi-cli-<version>-all.jar generate fromTemplate asyncapi.yml markdown -o docs

# example set: Spring producers/consumers + models (flavor spring-kafka | spring-cloud-stream)
asyncapi generate fromTemplate asyncapi.yml asyncapi-generator-templates/spring -o out -p flavor=spring-cloud-stream   -p modelPackage=com.example.model -p producerApiPackage=com.example.producer -p consumerApiPackage=com.example.consumer
```

Template sets: built-in name (`markdown`, `html`), directory (e.g. [asyncapi-generator-templates/spring](asyncapi-generator-templates/spring)),
`.zip`, https zip, `git+https://...`, and on the JVM `classpath:`/`jar:`.

## Usage from Maven

[asyncapi-maven-plugin](asyncapi-maven-plugin/README.md): goal `models` (= `generate models`) and `generate`
(= `generate fromTemplate`); generated sources are added to the build.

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

## Usage from Node.js

Through the CLI (`@asyncapi/cli-kmp`, above). The libraries are not published to npm yet; the parser's JS target
exports `parseAsyncApiText` ([asyncapi-parser](asyncapi-parser/README.md)).

## Usage from Java

Same API as Kotlin (D9), hooks as lambdas. Options, preset options, preset hook groups and constraint steps have builders (`X.builder()...build()`, `x.toBuilder()`; required values go to `builder(...)`), so Java sets only what it needs; `@JvmOverloads` constructors remain. Type mappings and constraints: `JavaDefaultTypeMapping.toBuilder()`. Preset/constraint factories live in `<Lang>Presets`/`<Lang>Constrainers`; the suspend `$ref` entry points have blocking variants in `ModelinaBlocking`. Parser: `JavaAsyncApiParser`, `AsyncApiParserOptions.builder()` ([asyncapi-parser](asyncapi-parser/README.md)).

```java
JavaOptions options = JavaOptions.builder()
    .collectionType(JavaCollectionType.LIST)
    .addPreset(JavaPresets.javaCommonPreset(JavaCommonPresetOptions.builder().marshalling(true).build()))
    .addPreset(new JavaPreset(JavaClassPreset.builder().additionalContent(args -> args.getContent() + "\n// custom").build()))
    .processorOptions(ProcessorOptions.builder()
        .jsonSchema(JsonSchemaOptions.builder().interpretSingleEnumAsConst(true).build())
        .build())
    .build();
JavaGenerator generator = new JavaGenerator(options);
List<OutputModel> models = generator.generateCompleteModels(schema, new JavaCompleteModelOptions("com.example"));
generator.generateToFiles(schema, "out", new JavaCompleteModelOptions("com.example"));
// JSON Schema with $refs
ModelinaBlocking.generateCompleteModelsResolvingRefsBlocking(generator, schema, new JavaCompleteModelOptions("com.example"));
```

`schema` is a map-contract value (`Map`/`List`/scalars), e.g. an AsyncAPI document: `JavaAsyncApiParser.fromText(yaml).dereference().applyTraits().convertSchemaFormats().assignParserIds().getDocument().getEffectiveRoot()`.

## Usage from Gradle (jbang)

No native Gradle plugin: run the CLI through the jbang alias `asyncapi` of this repository's
[jbang-catalog.json](jbang-catalog.json) with the [jbang Gradle plugin](https://github.com/jbangdev/jbang-gradle-plugin)
(`dev.jbang`, task type `JBangTask`; uses `jbang` from PATH or downloads it).

```kotlin
plugins {
    java
    id("dev.jbang") version "0.4.0"
}

val asyncapiModels by tasks.registering(dev.jbang.gradle.tasks.JBangTask::class) {
    script.set("asyncapi@asyncapi/asyncapi-tools-kmp")
    args.set(listOf(
        "generate", "models", "java", "src/main/asyncapi/asyncapi.yml",
        "-o", "build/generated/asyncapi", "--packageName", "com.example.model",
    ))
    trusts.set(listOf("https://github.com/asyncapi/"))
}

sourceSets.main { java.srcDir(layout.buildDirectory.dir("generated/asyncapi")) }
tasks.compileJava { dependsOn(asyncapiModels) }
```

Same for `generate fromTemplate <file> <set> -o <dir>`.

## Layout

```
<module>/                       see the table above; <module>/gradle.properties = POM metadata
asyncapi-generator-templates/   template sets (not built-in): spring (spring-kafka, spring-cloud-stream flavors)
playground/<stack>/             end-to-end examples (spring: plain Maven project), not in the Gradle build
testing/oracle/                 goldens recorded from the original JavaScript tools, and the harness that records them
docs/                           decisions, contracts; docs/porting = working notes of the port
gradle/build-logic/             Gradle convention plugins shared by the modules
gradle/libs.versions.toml       version catalog
gradle.properties               version of every module (one release train, RELEASING.md)
```

## Build

JDK 17+ (see `.sdkmanrc`), Node.js 18+. Gradle 9.9, Kotlin 2.5.

```bash
./gradlew build                      # all modules
./gradlew :asyncapi-parser:jvmTest   # one module
```

Versioning and releases: [RELEASING.md](RELEASING.md).

## License

[Apache-2.0](LICENSE)
