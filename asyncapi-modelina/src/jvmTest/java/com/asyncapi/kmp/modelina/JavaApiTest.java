package com.asyncapi.kmp.modelina;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import com.asyncapi.kmp.modelina.constrain.ModelNameContext;
import com.asyncapi.kmp.modelina.generators.AbstractGenerator;
import com.asyncapi.kmp.modelina.generators.Indentation;
import com.asyncapi.kmp.modelina.generators.ModelinaBlocking;
import com.asyncapi.kmp.modelina.generators.cplusplus.*;
import com.asyncapi.kmp.modelina.generators.csharp.*;
import com.asyncapi.kmp.modelina.generators.dart.*;
import com.asyncapi.kmp.modelina.generators.go.*;
import com.asyncapi.kmp.modelina.generators.java.*;
import com.asyncapi.kmp.modelina.generators.javascript.*;
import com.asyncapi.kmp.modelina.generators.kotlin.*;
import com.asyncapi.kmp.modelina.generators.php.*;
import com.asyncapi.kmp.modelina.generators.python.*;
import com.asyncapi.kmp.modelina.generators.rust.*;
import com.asyncapi.kmp.modelina.generators.scala.*;
import com.asyncapi.kmp.modelina.generators.typescript.*;
import com.asyncapi.kmp.modelina.input.InputProcessor;
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel;
import com.asyncapi.kmp.modelina.metamodel.JsonSchemaOptions;
import com.asyncapi.kmp.modelina.metamodel.OutputModel;
import com.asyncapi.kmp.modelina.metamodel.ProcessorOptions;
import com.asyncapi.kmp.modelina.util.FormatHelpers;
import com.asyncapi.kmp.modelina.util.IndentationTypes;
import com.asyncapi.kmp.modelina.util.ModelLogger;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import kotlin.Unit;
import kotlin.jvm.functions.Function1;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

/**
 * The public API as Java sees it (D9): `@JvmOverloads` constructors/factories, builders (M6.016), `<Lang>Presets`/`<Lang>Constrainers`
 * facades, hooks as lambdas, `ModelinaBlocking` for the `$ref` entry points. Per language: a generator run with
 * options, a preset factory, a lambda hook, `generateToFiles` and the blocking `$ref` entry point.
 */
public class JavaApiTest {
    private static final String MARKER = "JAVA_HOOK";
    private static final ModelLogger LOGGER = new ModelLogger() { };

    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    private static Map<String, Object> obj(Object... keyValues) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i < keyValues.length; i += 2) {
            map.put((String) keyValues[i], keyValues[i + 1]);
        }
        return map;
    }

    private static Map<String, Object> schema() {
        return obj(
            "$id", "Root",
            "type", "object",
            "properties", obj("name", obj("type", "string"), "age", obj("type", "integer")));
    }

    private static Map<String, Object> refSchema() {
        return obj(
            "$id", "Root",
            "type", "object",
            "properties", obj("address", obj("$ref", "#/definitions/Address")),
            "definitions", obj("Address", obj("type", "object", "properties", obj("postcode", obj("type", "string")))));
    }

    private static String marker(String content) {
        return content + "\n" + MARKER;
    }

    /** Constraint factories return Kotlin function types: plain `Function1` lambdas from Java. */
    private static <O> void assertConstrained(Function1<ModelNameContext<O>, String> constraint, O options) {
        String name = constraint.invoke(new ModelNameContext<>("my model", options));
        assertFalse(name, name.isEmpty() || name.contains(" "));
    }

    /** Shared part of every language: complete models, files, blocking `$ref` resolution. */
    private <CO> void verify(AbstractGenerator<?, ?, ?, CO> generator, CO completeOptions, String language) throws IOException {
        List<OutputModel> models = generator.generateCompleteModels(schema(), completeOptions);
        assertTrue(language + ": hook output", models.stream().anyMatch(m -> m.getResult().contains(MARKER)));

        Path dir = tmp.newFolder(language).toPath();
        List<OutputModel> written = generator.generateToFiles(schema(), dir.toString(), completeOptions);
        assertFalse(written.isEmpty());
        List<String> files;
        try (Stream<Path> walk = Files.walk(dir)) {
            files = walk.filter(Files::isRegularFile).map(JavaApiTest::read).collect(Collectors.toList());
        }
        for (OutputModel model : written) {
            assertTrue(language + ": file of " + model.getModelName(), files.contains(model.getResult()));
        }

        List<OutputModel> resolved = ModelinaBlocking.generateCompleteModelsResolvingRefsBlocking(generator, refSchema(), completeOptions);
        assertTrue(language + ": $ref resolved", resolved.stream().anyMatch(m -> m.getResult().toLowerCase().contains("postcode")));
    }

    private static String read(Path path) {
        try {
            return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    public void typescript() throws IOException {
        assertEquals(NamedArgOptions.typescript(), TypeScriptOptions.builder().rawPropertyNames(true).build());
        TypeScriptOptions options = TypeScriptOptions.builder()
            .indentation(Indentation.builder().size(4).build())
            .addPreset(TypeScriptPresets.typeScriptCommonPreset(TsCommonPresetOptions.builder().marshalling(true).build()))
            .addPreset(new TypeScriptPreset(TsClassPreset.builder().additionalContent(args -> marker(args.getContent())).build()))
            .build();
        assertEquals(new Indentation(IndentationTypes.SPACES, 4), options.getIndentation());
        TypeScriptGenerator generator = new TypeScriptGenerator(options);
        assertTrue(generator.generateCompleteModels(schema()).get(0).getResult().contains("public marshal()"));
        assertConstrained(TypeScriptConstrainers.typeScriptModelNameConstraint(), options);
        verify(generator, new TypeScriptCompleteModelOptions(TsExportType.NAMED), "typescript");
    }

    @Test
    public void java() throws IOException {
        assertEquals(NamedArgOptions.java(), JavaOptions.builder().useOptionalForNullableProperties(true).build());
        JavaOptions options = JavaOptions.builder()
            .addPreset(JavaPresets.javaCommonPreset(JavaCommonPresetOptions.builder().build()))
            .addPreset(new JavaPreset(JavaClassPreset.builder().additionalContent(args -> marker(args.getContent())).build()))
            .build();
        JavaGenerator generator = new JavaGenerator(options);
        assertConstrained(JavaConstrainers.javaModelNameConstraint(), options);
        verify(generator, new JavaCompleteModelOptions("com.example"), "java");
    }

    @Test
    public void csharp() throws IOException {
        assertEquals(NamedArgOptions.csharp(), CSharpOptions.builder().handleNullable(true).build());
        CSharpOptions options = CSharpOptions.builder()
            .presets(List.of(CSharpPresets.csharpJsonSerializerPreset()))
            .addPreset(new CSharpPreset(CSharpClassPreset.builder().additionalContent(args -> marker(args.getContent())).build()))
            .build();
        CSharpGenerator generator = new CSharpGenerator(options);
        assertConstrained(CSharpConstrainers.csharpModelNameConstraint(), options);
        verify(generator, new CSharpCompleteModelOptions("Example"), "csharp");
    }

    @Test
    public void go() throws IOException {
        assertEquals(NamedArgOptions.go(), GoOptions.builder().unionArrModelName("Arr").build());
        GoOptions options = GoOptions.builder()
            .addPreset(GoPresets.goDescriptionPreset())
            .addPreset(GoPreset.builder()
                .struct(GoStructPreset.builder().additionalContent(args -> marker(args.getContent())).build())
                .enumPreset(null)
                .build())
            .build();
        GoGenerator generator = new GoGenerator(options);
        assertConstrained(GoConstrainers.goModelNameConstraint(), options);
        verify(generator, new GoCompleteModelOptions("example"), "go");
    }

    @Test
    public void kotlin() throws IOException {
        assertEquals(NamedArgOptions.kotlin(), KotlinOptions.builder().collectionType(KotlinCollectionType.ARRAY).build());
        KotlinOptions options = KotlinOptions.builder()
            .addPreset(KotlinPresets.kotlinDescriptionPreset())
            .addPreset(new KotlinPreset(KotlinClassPreset.builder().additionalContent(args -> marker(args.getContent())).build()))
            .build();
        KotlinGenerator generator = new KotlinGenerator(options);
        assertConstrained(KotlinConstrainers.kotlinModelNameConstraint(), options);
        verify(generator, new KotlinCompleteModelOptions("com.example"), "kotlin");
    }

    @Test
    public void scala() throws IOException {
        assertEquals(NamedArgOptions.scala(), ScalaOptions.builder().collectionType(ScalaCollectionType.ARRAY).build());
        ScalaOptions options = ScalaOptions.builder()
            .addPreset(ScalaPresets.scalaDescriptionPreset())
            .addPreset(new ScalaPreset(ScalaClassPreset.builder().additionalContent(args -> marker(args.getContent())).build()))
            .build();
        ScalaGenerator generator = new ScalaGenerator(options);
        assertConstrained(ScalaConstrainers.scalaModelNameConstraint(), options);
        verify(generator, new ScalaCompleteModelOptions("com.example"), "scala");
    }

    @Test
    public void python() throws IOException {
        assertEquals(NamedArgOptions.python(LOGGER), PythonOptions.builder().logger(LOGGER).build());
        PythonOptions options = PythonOptions.builder()
            .addPreset(PythonPresets.pythonJsonSerializerPreset())
            .addPreset(new PythonPreset(PythonClassPreset.builder().additionalContent(args -> marker(args.getContent())).build()))
            .build();
        PythonGenerator generator = new PythonGenerator(options);
        assertConstrained(PythonConstrainers.pythonModelNameConstraint(), options);
        verify(generator, new PythonCompleteModelOptions("example"), "python");
    }

    @Test
    public void php() throws IOException {
        assertEquals(NamedArgOptions.php(LOGGER), PhpOptions.builder().logger(LOGGER).build());
        PhpOptions options = PhpOptions.builder()
            .addPreset(PhpPresets.phpDescriptionPreset())
            .addPreset(new PhpPreset(PhpClassPreset.builder().additionalContent(args -> marker(args.getContent())).build()))
            .build();
        PhpGenerator generator = new PhpGenerator(options);
        assertConstrained(PhpConstrainers.phpModelNameConstraint(), options);
        verify(generator, new PhpCompleteModelOptions("Example"), "php");
    }

    @Test
    public void dart() throws IOException {
        assertEquals(NamedArgOptions.dart(LOGGER), DartOptions.builder().logger(LOGGER).build());
        DartOptions options = DartOptions.builder()
            .addPreset(DartPresets.dartJsonSerializablePreset())
            .addPreset(new DartPreset(DartClassPreset.builder().additionalContent(args -> marker(args.getContent())).build()))
            .build();
        DartGenerator generator = new DartGenerator(options);
        assertConstrained(DartConstrainers.dartModelNameConstraint(), options);
        verify(generator, new DartCompleteModelOptions("example"), "dart");
    }

    @Test
    public void javascript() throws IOException {
        assertEquals(NamedArgOptions.javascript(), JavaScriptOptions.builder().moduleSystem(JsModuleSystem.CJS).build());
        JavaScriptOptions options = JavaScriptOptions.builder()
            .addPreset(JavaScriptPresets.javaScriptCommonPreset(JsCommonPresetOptions.builder().marshalling(true).build()))
            .addPreset(new JavaScriptPreset(JsClassPreset.builder().additionalContent(args -> marker(args.getContent())).build()))
            .build();
        JavaScriptGenerator generator = new JavaScriptGenerator(options);
        assertConstrained(JavaScriptConstrainers.javaScriptModelNameConstraint(), options);
        verify(generator, new JavaScriptCompleteModelOptions(), "javascript");
    }

    @Test
    public void rust() throws IOException {
        assertEquals(NamedArgOptions.rust(LOGGER), RustOptions.builder().logger(LOGGER).build());
        RustOptions options = RustOptions.builder()
            .addPreset(RustPresets.rustCommonPreset(RustCommonPresetOptions.builder().implementNew(false).build()))
            .addPreset(new RustPreset(RustStructPreset.builder().additionalContent(args -> marker(args.getContent())).build()))
            .build();
        RustGenerator generator = new RustGenerator(options);
        assertConstrained(RustConstrainers.rustModelNameConstraint(), options);
        verify(generator, new RustCompleteModelOptions(false), "rust");
        Path dir = tmp.newFolder("rust-package").toPath();
        assertFalse(ModelinaBlocking.generateToPackageResolvingRefsBlocking(generator, refSchema(), dir.toString()).isEmpty());
        assertTrue(Files.exists(dir.resolve("Cargo.toml")));
    }

    @Test
    public void cplusplus() throws IOException {
        // No preset factory besides the default preset in C++.
        assertEquals(NamedArgOptions.cplusplus(), CplusplusOptions.builder().namespace("Ns").build());
        CplusplusOptions options = CplusplusOptions.builder()
            .addPreset(new CplusplusPreset(CplusplusClassPreset.builder().additionalContent(args -> marker(args.getContent())).build()))
            .build();
        CplusplusGenerator generator = new CplusplusGenerator(options);
        assertSame(CplusplusPresets.getCplusplusDefaultPreset(), options.getDefaultPreset());
        assertConstrained(CplusplusConstrainers.cplusplusModelNameConstraint(), options);
        verify(generator, Unit.INSTANCE, "cplusplus");
        assertFalse(ModelinaBlocking.generateCompleteModelsResolvingRefsBlocking(generator, refSchema()).isEmpty());
    }

    /** Builders (M6.016): late params only, nested option classes, `toBuilder` round-trips, constraints and type mappings. */
    @Test
    public void builders() {
        ProcessorOptions processorOptions = ProcessorOptions.builder()
            .jsonSchema(JsonSchemaOptions.builder().interpretSingleEnumAsConst(true).build())
            .avro(true)
            .build();
        assertEquals(NamedArgOptions.processorOptions(), processorOptions);
        assertEquals(processorOptions, processorOptions.toBuilder().build());
        assertEquals(NamedArgOptions.javaCommonPresetOptions(), JavaCommonPresetOptions.builder().marshalling(true).build());
        assertEquals(NamedArgOptions.rustCompleteModelOptions(),
            RustCompleteModelOptions.builder().packageOptions(RustPackageOptions.builder().edition("2021").build()).build());

        JavaOptions options = JavaOptions.builder().modelType(JavaModelType.RECORD).processorOptions(processorOptions).build();
        JavaOptions changed = options.toBuilder().useOptionalForNullableProperties(true).build();
        assertEquals(options, options.toBuilder().build());
        assertEquals(JavaModelType.RECORD, changed.getModelType());
        assertSame(processorOptions, changed.getProcessorOptions());
        assertTrue(changed.getUseOptionalForNullableProperties());

        // Constraint steps and type mappings: override one, keep the defaults.
        JavaModelNameConstraints nameConstraints = JavaModelNameConstraints.builder().namingFormatter(String::toUpperCase).build();
        JavaOptions custom = JavaOptions.builder()
            .constraints(JavaConstrainers.getJavaDefaultConstraints().toBuilder()
                .modelName(JavaConstrainers.javaModelNameConstraint(nameConstraints))
                .build())
            .typeMapping(JavaConstrainers.getJavaDefaultTypeMapping().toBuilder().String(context -> "CharSequence").build())
            .build();
        String result = new JavaGenerator(custom).generate(schema()).get(0).getResult();
        assertTrue(result, result.contains("class ROOT"));
        assertTrue(result, result.contains("private CharSequence name;"));
    }

    /** Logger with Java default methods, processor options, blocking input processing, static helpers. */
    @Test
    public void processorAndLogger() {
        List<String> warnings = new ArrayList<>();
        ModelLogger logger = new ModelLogger() {
            @Override
            public void warn(String message, Object... context) {
                warnings.add(message);
            }
        };
        logger.debug("ignored");
        logger.warn("kept");
        assertEquals(List.of("kept"), warnings);
        assertSame(ModelLogger.NONE, new ProcessorOptions().getLogger());

        ProcessorOptions processorOptions = new ProcessorOptions(new JsonSchemaOptions(true));
        InputProcessor processor = new InputProcessor(InputProcessor.defaultProcessors());
        InputMetaModel inputModel = ModelinaBlocking.processResolvingRefsBlocking(processor, refSchema(), processorOptions);
        assertFalse(inputModel.getModels().isEmpty());
        assertFalse(processor.process(schema()).getModels().isEmpty());

        assertEquals("MyModel", FormatHelpers.toPascalCase("my model"));
    }
}
