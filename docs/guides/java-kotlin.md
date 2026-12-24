# Java and Kotlin libraries

The modules are ordinary libraries, Java 17+. Artifacts `com.asyncapi.kmp:<module>`; in Maven add the suffix `-jvm`
(`asyncapi-parser-jvm`), Gradle picks it by itself.

| you want to | module |
|---|---|
| run the generators from your own tool | `asyncapi-engine` |
| read, validate or navigate a document | `asyncapi-parser` |
| control how models are generated | `asyncapi-modelina` |

Every asynchronous Kotlin function has a blocking counterpart for Java.

## Run a generator

Same steps as the CLI. Relative paths resolve against the directory given to the constructor.

```java
import com.asyncapi.kmp.engine.api.*;

var generation = new BlockingAsyncApiGeneration("/path/to/project");

GenerationReport models = generation.models(
    new ModelsRequest("asyncapi.yml", "java", "build/generated/models", "com.example.model"));
System.out.println(models.getFiles());

generation.fromTemplate(new TemplateRequest("asyncapi.yml", "markdown", "build/docs"));
```

```kotlin
val generation = AsyncApiGeneration("/path/to/project")
val report = generation.fromTemplate(
    TemplateRequest(
        input = "asyncapi.yml",
        templateSet = "asyncapi-generator-templates/spring",
        outputDirectory = "build/generated",
        options = mapOf("role" to "provider", "producerApiPackage" to "com.example.events", "modelPackage" to "com.example.model"),
    ),
)
```

A failure throws `GenerationException` with the CLI's error `code` and `exitCode`.

## Read a document

```java
import com.asyncapi.kmp.parser.*;

AsyncApiDocument document = JavaAsyncApiParser.from(new File("asyncapi.yml"))
    .validate()
    .dereference()
    .applyTraits()
    .getDocument();

document.getParserDiagnostics().forEach(d -> System.out.println(d.getPointer() + ": " + d.getMessage()));
document.operations().forEach(o -> System.out.println(o.getAction() + " " + o.getId()));
```

Entries carry `id`, `pointer` and `value` (a map); `document.operationMessages(id)` applies the AsyncAPI 3 rules. More:
[asyncapi-parser](../../asyncapi-parser/README.md).

## Generate models with your own settings

Modelina reads a *resolved* document: dereferenced, traits applied, schemas converted, ids assigned.

```java
import com.asyncapi.kmp.modelina.generators.java.*;

Object document = JavaAsyncApiParser.from(new File("asyncapi.yml"))
    .dereference().applyTraits().convertSchemaFormats().assignParserIds()
    .getDocument().getEffectiveRoot();

JavaOptions options = JavaOptions.builder()
    .collectionType(JavaCollectionType.LIST)
    .addPreset(new JavaPreset(JavaClassPreset.builder()
        .additionalContent(args -> args.getContent() + "\n// custom").build()))
    .build();

new JavaGenerator(options).generateToFiles(document, "out", new JavaCompleteModelOptions("com.example.model"));
```

Each language has the same shape: `<Lang>Generator`, `<Lang>Options`, `<Lang>Preset`, and ready-made presets in
`<Lang>Presets`. A plain JSON Schema (as a `Map`) is accepted in place of the document; when it has `$ref`s, use the entry
points of `ModelinaBlocking`.
