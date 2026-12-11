# asyncapi-tools-kmp

AsyncAPI tooling for Kotlin Multiplatform. One Kotlin codebase for JVM (Java/Kotlin), Node.js (KMP JS) and, later, native shared libraries for .NET and Python.

Context: [asyncapi/community#3664](https://github.com/asyncapi/community/issues/3664).

| Module | Artifact | npm | Status |
|---|---|---|---|
| [asyncapi-parser](asyncapi-parser) | `com.asyncapi.kmp:asyncapi-parser` | `@asyncapi/parser-kmp` | imported from `ZenWave360/asyncapi-parser-kmp` (history kept) |
| [asyncapi-modelina](asyncapi-modelina) | `com.asyncapi.kmp:asyncapi-modelina` | `@asyncapi/modelina-kmp` | skeleton |
| [asyncapi-cli](asyncapi-cli) | `com.asyncapi.kmp:asyncapi-cli` | `@asyncapi/cli-kmp` | skeleton |
| [handlebars-kmp](handlebars-kmp) | `com.asyncapi.kmp:handlebars-kmp` | - | D37; spec suites on by default (`-Phandlebars.spec=false` to skip) |
| [asyncapi-tools](asyncapi-tools) | `com.asyncapi.kmp:asyncapi-tools` | - | optimize (`@asyncapi/optimizer` 2.0.1); diff TBD (C.015) |
| [asyncapi-generator](asyncapi-generator) | `com.asyncapi.kmp:asyncapi-generator` | - | template-set SDK generator (D34–D40) |
| [asyncapi-generator-html](asyncapi-generator-html) | `com.asyncapi.kmp:asyncapi-generator-html` | - | built-in `html` set (D39; ~3 MB react-component bundle): `HtmlTemplateSet.register(...)` + `HtmlTemplateSet.HELPERS` |
| [asyncapi-maven-plugin](asyncapi-maven-plugin) | `com.asyncapi.kmp:asyncapi-maven-plugin` | - | Maven goals `models`, `generate` (asyncapi-cli generation API) |

Rules:
- `asyncapi-modelina` does not depend on `asyncapi-parser`. Both share the resolved map-of-maps contract.
- `asyncapi-cli` orchestrates parser + modelina + generator (+ `asyncapi-generator-html`).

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

Same for `generate fromTemplate <file> <set> -o <dir>`. Maven: [asyncapi-maven-plugin](asyncapi-maven-plugin).

## Layout

```
build-logic/              convention plugins: asyncapi.kmp-library, asyncapi.publish
gradle/libs.versions.toml shared version catalog
gradle.properties         version of every module (one release train, RELEASING.md)
<module>/gradle.properties  POM metadata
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
