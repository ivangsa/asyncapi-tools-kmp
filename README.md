# asyncapi-tools-kmp

AsyncAPI tooling for Kotlin Multiplatform. One Kotlin codebase for JVM (Java/Kotlin), Node.js (KMP JS) and, later, native shared libraries for .NET and Python.

Context: [asyncapi/community#3664](https://github.com/asyncapi/community/issues/3664).

| Module | Artifact | npm | Status |
|---|---|---|---|
| [asyncapi-parser](asyncapi-parser) | `com.asyncapi.kmp:asyncapi-parser` | `@asyncapi/parser-kmp` | imported from `ZenWave360/asyncapi-parser-kmp` (history kept) |
| [asyncapi-modelina](asyncapi-modelina) | `com.asyncapi.kmp:asyncapi-modelina` | `@asyncapi/modelina-kmp` | skeleton |
| [asyncapi-cli](asyncapi-cli) | `com.asyncapi.kmp:asyncapi-cli` | `@asyncapi/cli-kmp` | skeleton |

Rules:
- `asyncapi-modelina` does not depend on `asyncapi-parser`. Both share the resolved map-of-maps contract.
- `asyncapi-cli` orchestrates parser + modelina.

## Usage from Java

Same API as Kotlin (D9): `@JvmOverloads` constructors and factories, hooks as lambdas. Preset/constraint factories live in `<Lang>Presets`/`<Lang>Constrainers`; the suspend `$ref` entry points have blocking variants in `ModelinaBlocking`. Parser: `JavaAsyncApiParser` ([asyncapi-parser](asyncapi-parser/README.md)).

```java
JavaOptions options = new JavaOptions(new Indentation(), List.of(
    JavaPresets.javaCommonPreset(new JavaCommonPresetOptions()),
    new JavaPreset(new JavaClassPreset(null, args -> args.getContent() + "\n// custom"))));
JavaGenerator generator = new JavaGenerator(options);
List<OutputModel> models = generator.generateCompleteModels(schema, new JavaCompleteModelOptions("com.example"));
generator.generateToFiles(schema, "out", new JavaCompleteModelOptions("com.example"));
// JSON Schema with $refs
ModelinaBlocking.generateCompleteModelsResolvingRefsBlocking(generator, schema, new JavaCompleteModelOptions("com.example"));
```

`schema` is a map-contract value (`Map`/`List`/scalars), e.g. an AsyncAPI document: `JavaAsyncApiParser.fromText(yaml).dereference().applyTraits().convertSchemaFormats().assignParserIds().getDocument().getEffectiveRoot()`.

## Layout

```
build-logic/              convention plugins: asyncapi.kmp-library, asyncapi.publish
gradle/libs.versions.toml shared version catalog
<module>/gradle.properties  module version + POM metadata
<module>/release-notes/   per-module release notes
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
