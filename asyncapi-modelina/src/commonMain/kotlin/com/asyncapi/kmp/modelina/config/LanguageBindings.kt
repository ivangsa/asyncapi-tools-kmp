package com.asyncapi.kmp.modelina.config

import com.asyncapi.kmp.modelina.generators.cplusplus.CplusplusDependencyManager
import com.asyncapi.kmp.modelina.generators.cplusplus.CplusplusGenerator
import com.asyncapi.kmp.modelina.generators.cplusplus.CplusplusOptions
import com.asyncapi.kmp.modelina.generators.cplusplus.CplusplusPreset
import com.asyncapi.kmp.modelina.generators.csharp.CSharpCollectionType
import com.asyncapi.kmp.modelina.generators.csharp.CSharpCommonPresetOptions
import com.asyncapi.kmp.modelina.generators.csharp.CSharpCompleteModelOptions
import com.asyncapi.kmp.modelina.generators.csharp.CSharpDependencyManager
import com.asyncapi.kmp.modelina.generators.csharp.CSharpGenerator
import com.asyncapi.kmp.modelina.generators.csharp.CSharpModelType
import com.asyncapi.kmp.modelina.generators.csharp.CSharpNewtonsoftSerializerPresetOptions
import com.asyncapi.kmp.modelina.generators.csharp.CSharpOptions
import com.asyncapi.kmp.modelina.generators.csharp.CSharpPreset
import com.asyncapi.kmp.modelina.generators.csharp.csharpCommonPreset
import com.asyncapi.kmp.modelina.generators.csharp.csharpJsonSerializerPreset
import com.asyncapi.kmp.modelina.generators.csharp.csharpNewtonsoftSerializerPreset
import com.asyncapi.kmp.modelina.generators.dart.DartCompleteModelOptions
import com.asyncapi.kmp.modelina.generators.dart.DartDependencyManager
import com.asyncapi.kmp.modelina.generators.dart.DartGenerator
import com.asyncapi.kmp.modelina.generators.dart.DartOptions
import com.asyncapi.kmp.modelina.generators.dart.DartPreset
import com.asyncapi.kmp.modelina.generators.dart.dartJsonSerializablePreset
import com.asyncapi.kmp.modelina.generators.go.GoCommonPresetOptions
import com.asyncapi.kmp.modelina.generators.go.GoCompleteModelOptions
import com.asyncapi.kmp.modelina.generators.go.GoDependencyManager
import com.asyncapi.kmp.modelina.generators.go.GoGenerator
import com.asyncapi.kmp.modelina.generators.go.GoOptions
import com.asyncapi.kmp.modelina.generators.go.GoPreset
import com.asyncapi.kmp.modelina.generators.go.goCommonPreset
import com.asyncapi.kmp.modelina.generators.go.goDescriptionPreset
import com.asyncapi.kmp.modelina.generators.java.JavaCollectionType
import com.asyncapi.kmp.modelina.generators.java.JavaCommonPresetOptions
import com.asyncapi.kmp.modelina.generators.java.JavaCompleteModelOptions
import com.asyncapi.kmp.modelina.generators.java.JavaConstraintsPresetOptions
import com.asyncapi.kmp.modelina.generators.java.JavaDependencyManager
import com.asyncapi.kmp.modelina.generators.java.JavaGenerator
import com.asyncapi.kmp.modelina.generators.java.JavaModelType
import com.asyncapi.kmp.modelina.generators.java.JavaOptions
import com.asyncapi.kmp.modelina.generators.java.JavaPreset
import com.asyncapi.kmp.modelina.generators.java.javaCommonPreset
import com.asyncapi.kmp.modelina.generators.java.javaConstraintsPreset
import com.asyncapi.kmp.modelina.generators.java.javaDescriptionPreset
import com.asyncapi.kmp.modelina.generators.java.javaJacksonPreset
import com.asyncapi.kmp.modelina.generators.javascript.JavaScriptCompleteModelOptions
import com.asyncapi.kmp.modelina.generators.javascript.JavaScriptDependencyManager
import com.asyncapi.kmp.modelina.generators.javascript.JavaScriptGenerator
import com.asyncapi.kmp.modelina.generators.javascript.JavaScriptOptions
import com.asyncapi.kmp.modelina.generators.javascript.JavaScriptPreset
import com.asyncapi.kmp.modelina.generators.javascript.JsCommonPresetOptions
import com.asyncapi.kmp.modelina.generators.javascript.JsModuleSystem
import com.asyncapi.kmp.modelina.generators.javascript.javaScriptCommonPreset
import com.asyncapi.kmp.modelina.generators.kotlin.KotlinCollectionType
import com.asyncapi.kmp.modelina.generators.kotlin.KotlinCompleteModelOptions
import com.asyncapi.kmp.modelina.generators.kotlin.KotlinConstraintsPresetOptions
import com.asyncapi.kmp.modelina.generators.kotlin.KotlinDependencyManager
import com.asyncapi.kmp.modelina.generators.kotlin.KotlinGenerator
import com.asyncapi.kmp.modelina.generators.kotlin.KotlinOptions
import com.asyncapi.kmp.modelina.generators.kotlin.KotlinPreset
import com.asyncapi.kmp.modelina.generators.kotlin.kotlinConstraintsPreset
import com.asyncapi.kmp.modelina.generators.kotlin.kotlinDescriptionPreset
import com.asyncapi.kmp.modelina.generators.php.PhpCompleteModelOptions
import com.asyncapi.kmp.modelina.generators.php.PhpDependencyManager
import com.asyncapi.kmp.modelina.generators.php.PhpGenerator
import com.asyncapi.kmp.modelina.generators.php.PhpOptions
import com.asyncapi.kmp.modelina.generators.php.PhpPreset
import com.asyncapi.kmp.modelina.generators.php.phpDescriptionPreset
import com.asyncapi.kmp.modelina.generators.php.phpJsonSerializablePreset
import com.asyncapi.kmp.modelina.generators.python.PythonCompleteModelOptions
import com.asyncapi.kmp.modelina.generators.python.PythonDependencyManager
import com.asyncapi.kmp.modelina.generators.python.PythonGenerator
import com.asyncapi.kmp.modelina.generators.python.PythonOptions
import com.asyncapi.kmp.modelina.generators.python.PythonPreset
import com.asyncapi.kmp.modelina.generators.python.pythonAttrsPreset
import com.asyncapi.kmp.modelina.generators.python.pythonDataClassPreset
import com.asyncapi.kmp.modelina.generators.python.pythonJsonSerializerPreset
import com.asyncapi.kmp.modelina.generators.python.pythonPydanticPreset
import com.asyncapi.kmp.modelina.generators.rust.RustCommonPresetOptions
import com.asyncapi.kmp.modelina.generators.rust.RustCompleteModelOptions
import com.asyncapi.kmp.modelina.generators.rust.RustDependencyManager
import com.asyncapi.kmp.modelina.generators.rust.RustGenerator
import com.asyncapi.kmp.modelina.generators.rust.RustOptions
import com.asyncapi.kmp.modelina.generators.rust.RustPackageFeatures
import com.asyncapi.kmp.modelina.generators.rust.RustPackageOptions
import com.asyncapi.kmp.modelina.generators.rust.RustPreset
import com.asyncapi.kmp.modelina.generators.rust.rustCommonPreset
import com.asyncapi.kmp.modelina.generators.scala.ScalaCollectionType
import com.asyncapi.kmp.modelina.generators.scala.ScalaCompleteModelOptions
import com.asyncapi.kmp.modelina.generators.scala.ScalaDependencyManager
import com.asyncapi.kmp.modelina.generators.scala.ScalaGenerator
import com.asyncapi.kmp.modelina.generators.scala.ScalaOptions
import com.asyncapi.kmp.modelina.generators.scala.ScalaPreset
import com.asyncapi.kmp.modelina.generators.scala.scalaDescriptionPreset
import com.asyncapi.kmp.modelina.generators.typescript.TsCommonPresetOptions
import com.asyncapi.kmp.modelina.generators.typescript.TsEnumType
import com.asyncapi.kmp.modelina.generators.typescript.TsExportType
import com.asyncapi.kmp.modelina.generators.typescript.TsMapType
import com.asyncapi.kmp.modelina.generators.typescript.TsModelType
import com.asyncapi.kmp.modelina.generators.typescript.TsModuleSystem
import com.asyncapi.kmp.modelina.generators.typescript.TypeScriptCompleteModelOptions
import com.asyncapi.kmp.modelina.generators.typescript.TypeScriptDependencyManager
import com.asyncapi.kmp.modelina.generators.typescript.TypeScriptGenerator
import com.asyncapi.kmp.modelina.generators.typescript.TypeScriptOptions
import com.asyncapi.kmp.modelina.generators.typescript.TypeScriptPreset
import com.asyncapi.kmp.modelina.generators.typescript.typeScriptCommonPreset
import com.asyncapi.kmp.modelina.generators.typescript.typeScriptDescriptionPreset

/**
 * Per-language decoders of generator options, complete-model options and built-in presets (D29). Defaults come from
 * the `<Lang>Options()` instance, so they cannot drift from the data classes.
 *
 * Option keys are the Kotlin property names; enum values match case-insensitively ignoring `-`/`_`.
 * Preset names: Kotlin factory name without language prefix and `Preset` suffix, kebab-case; upstream constant
 * names (`TS_COMMON_PRESET`) are aliases.
 */
internal object LanguageBindings {
    private val typescript = LanguageBinding<TypeScriptOptions, TypeScriptPreset, TypeScriptDependencyManager, TypeScriptCompleteModelOptions>(
        language = ModelinaLanguage.TYPESCRIPT,
        defaults = TypeScriptOptions(),
        presets = listOf(
            PresetSpec("common", listOf("TS_COMMON_PRESET")) { r ->
                val d = TsCommonPresetOptions()
                typeScriptCommonPreset(TsCommonPresetOptions(r.boolean("marshalling", d.marshalling), r.boolean("example", d.example)))
            },
            PresetSpec("description", listOf("TS_DESCRIPTION_PRESET")) { typeScriptDescriptionPreset() },
        ),
        decodeOptions = { d, r ->
            d.copy(
                indentation = r.indentation(d.indentation),
                modelType = r.enum("modelType", d.modelType),
                enumType = r.enum("enumType", d.enumType),
                mapType = r.enum("mapType", d.mapType),
                moduleSystem = r.enum("moduleSystem", d.moduleSystem),
                useJavascriptReservedKeywords = r.boolean("useJavascriptReservedKeywords", d.useJavascriptReservedKeywords),
                rawPropertyNames = r.boolean("rawPropertyNames", d.rawPropertyNames),
            )
        },
        withPresets = { o, presets, processor, logger -> o.copy(presets = presets, processorOptions = processor, logger = logger) },
        defaultComplete = TypeScriptCompleteModelOptions(),
        decodeComplete = { d, r -> d.copy(exportType = r.enum("exportType", d.exportType)) },
        newGenerator = { TypeScriptGenerator(it) },
    )

    private val csharp = LanguageBinding<CSharpOptions, CSharpPreset, CSharpDependencyManager, CSharpCompleteModelOptions>(
        language = ModelinaLanguage.CSHARP,
        defaults = CSharpOptions(),
        presets = listOf(
            PresetSpec("common", listOf("CSHARP_COMMON_PRESET")) { r ->
                val d = CSharpCommonPresetOptions()
                csharpCommonPreset(CSharpCommonPresetOptions(r.boolean("equal", d.equal), r.boolean("hash", d.hash)))
            },
            PresetSpec("json-serializer", listOf("CSHARP_JSON_SERIALIZER_PRESET")) { csharpJsonSerializerPreset() },
            PresetSpec("newtonsoft-serializer", listOf("CSHARP_NEWTONSOFT_SERIALIZER_PRESET")) { r ->
                val d = CSharpNewtonsoftSerializerPresetOptions()
                csharpNewtonsoftSerializerPreset(CSharpNewtonsoftSerializerPresetOptions(r.boolean("enforceRequired", d.enforceRequired)))
            },
        ),
        decodeOptions = { d, r ->
            d.copy(
                indentation = r.indentation(d.indentation),
                collectionType = r.enum<CSharpCollectionType>("collectionType", d.collectionType),
                modelType = r.enum<CSharpModelType>("modelType", d.modelType),
                autoImplementedProperties = r.boolean("autoImplementedProperties", d.autoImplementedProperties),
                handleNullable = r.boolean("handleNullable", d.handleNullable),
            )
        },
        withPresets = { o, presets, processor, logger -> o.copy(presets = presets, processorOptions = processor, logger = logger) },
        defaultComplete = CSharpCompleteModelOptions(),
        decodeComplete = { d, r -> d.copy(namespace = r.string("namespace", d.namespace)) },
        newGenerator = { CSharpGenerator(it) },
    )

    private val cplusplus = LanguageBinding<CplusplusOptions, CplusplusPreset, CplusplusDependencyManager, Unit>(
        language = ModelinaLanguage.CPLUSPLUS,
        defaults = CplusplusOptions(),
        presets = emptyList(),
        decodeOptions = { d, r ->
            d.copy(
                indentation = r.indentation(d.indentation),
                namespace = r.string("namespace", d.namespace),
            )
        },
        withPresets = { o, presets, processor, logger -> o.copy(presets = presets, processorOptions = processor, logger = logger) },
        defaultComplete = Unit,
        decodeComplete = { d, _ -> d },
        newGenerator = { CplusplusGenerator(it) },
    )

    private val dart = LanguageBinding<DartOptions, DartPreset, DartDependencyManager, DartCompleteModelOptions>(
        language = ModelinaLanguage.DART,
        defaults = DartOptions(),
        presets = listOf(
            PresetSpec("json-serializable", listOf("DART_JSON_PRESET")) { dartJsonSerializablePreset() },
        ),
        decodeOptions = { d, r -> d.copy(indentation = r.indentation(d.indentation)) },
        withPresets = { o, presets, processor, logger -> o.copy(presets = presets, processorOptions = processor, logger = logger) },
        defaultComplete = DartCompleteModelOptions(),
        decodeComplete = { d, r -> d.copy(packageName = r.string("packageName", d.packageName)) },
        newGenerator = { DartGenerator(it) },
    )

    private val go = LanguageBinding<GoOptions, GoPreset, GoDependencyManager, GoCompleteModelOptions>(
        language = ModelinaLanguage.GO,
        defaults = GoOptions(),
        presets = listOf(
            PresetSpec("common", listOf("GO_COMMON_PRESET")) { r ->
                val d = GoCommonPresetOptions()
                goCommonPreset(GoCommonPresetOptions(r.boolean("addJsonTag", d.addJsonTag)))
            },
            PresetSpec("description", listOf("GO_DESCRIPTION_PRESET")) { goDescriptionPreset() },
        ),
        decodeOptions = { d, r ->
            d.copy(
                indentation = r.indentation(d.indentation),
                unionAnyModelName = r.string("unionAnyModelName", d.unionAnyModelName),
                unionDictModelName = r.string("unionDictModelName", d.unionDictModelName),
                unionArrModelName = r.string("unionArrModelName", d.unionArrModelName),
            )
        },
        withPresets = { o, presets, processor, logger -> o.copy(presets = presets, processorOptions = processor, logger = logger) },
        defaultComplete = GoCompleteModelOptions(),
        decodeComplete = { d, r -> d.copy(packageName = r.string("packageName", d.packageName)) },
        newGenerator = { GoGenerator(it) },
    )

    private val java = LanguageBinding<JavaOptions, JavaPreset, JavaDependencyManager, JavaCompleteModelOptions>(
        language = ModelinaLanguage.JAVA,
        defaults = JavaOptions(),
        presets = listOf(
            PresetSpec("common", listOf("JAVA_COMMON_PRESET")) { r ->
                val d = JavaCommonPresetOptions()
                javaCommonPreset(
                    JavaCommonPresetOptions(
                        equal = r.boolean("equal", d.equal),
                        hashCode = r.boolean("hashCode", d.hashCode),
                        classToString = r.boolean("classToString", d.classToString),
                        marshalling = r.boolean("marshalling", d.marshalling),
                    ),
                )
            },
            PresetSpec("constraints", listOf("JAVA_CONSTRAINTS_PRESET")) { r ->
                val d = JavaConstraintsPresetOptions()
                javaConstraintsPreset(JavaConstraintsPresetOptions(r.boolean("useJakarta", d.useJakarta)))
            },
            PresetSpec("description", listOf("JAVA_DESCRIPTION_PRESET")) { javaDescriptionPreset() },
            PresetSpec("jackson", listOf("JAVA_JACKSON_PRESET")) { javaJacksonPreset() },
        ),
        decodeOptions = { d, r ->
            d.copy(
                indentation = r.indentation(d.indentation),
                collectionType = r.enum<JavaCollectionType>("collectionType", d.collectionType),
                modelType = r.enum<JavaModelType>("modelType", d.modelType),
                useModelNameAsConstForDiscriminatorProperty = r.boolean("useModelNameAsConstForDiscriminatorProperty", d.useModelNameAsConstForDiscriminatorProperty),
                useOptionalForNullableProperties = r.boolean("useOptionalForNullableProperties", d.useOptionalForNullableProperties),
            )
        },
        withPresets = { o, presets, processor, logger -> o.copy(presets = presets, processorOptions = processor, logger = logger) },
        defaultComplete = JavaCompleteModelOptions(),
        decodeComplete = { d, r -> d.copy(packageName = r.string("packageName", d.packageName)) },
        newGenerator = { JavaGenerator(it) },
    )

    private val javascript = LanguageBinding<JavaScriptOptions, JavaScriptPreset, JavaScriptDependencyManager, JavaScriptCompleteModelOptions>(
        language = ModelinaLanguage.JAVASCRIPT,
        defaults = JavaScriptOptions(),
        presets = listOf(
            PresetSpec("common", listOf("JS_COMMON_PRESET")) { r ->
                val d = JsCommonPresetOptions()
                javaScriptCommonPreset(JsCommonPresetOptions(r.boolean("marshalling", d.marshalling), r.boolean("example", d.example)))
            },
        ),
        decodeOptions = { d, r ->
            d.copy(
                indentation = r.indentation(d.indentation),
                moduleSystem = r.enum<JsModuleSystem>("moduleSystem", d.moduleSystem),
            )
        },
        withPresets = { o, presets, processor, logger -> o.copy(presets = presets, processorOptions = processor, logger = logger) },
        defaultComplete = JavaScriptCompleteModelOptions(),
        decodeComplete = { d, _ -> d },
        newGenerator = { JavaScriptGenerator(it) },
    )

    private val kotlin = LanguageBinding<KotlinOptions, KotlinPreset, KotlinDependencyManager, KotlinCompleteModelOptions>(
        language = ModelinaLanguage.KOTLIN,
        defaults = KotlinOptions(),
        presets = listOf(
            PresetSpec("constraints", listOf("KOTLIN_CONSTRAINTS_PRESET")) { r ->
                val d = KotlinConstraintsPresetOptions()
                kotlinConstraintsPreset(KotlinConstraintsPresetOptions(r.boolean("useJakarta", d.useJakarta)))
            },
            PresetSpec("description", listOf("KOTLIN_DESCRIPTION_PRESET")) { kotlinDescriptionPreset() },
        ),
        decodeOptions = { d, r ->
            d.copy(
                indentation = r.indentation(d.indentation),
                collectionType = r.enum<KotlinCollectionType>("collectionType", d.collectionType),
            )
        },
        withPresets = { o, presets, processor, logger -> o.copy(presets = presets, processorOptions = processor, logger = logger) },
        defaultComplete = KotlinCompleteModelOptions(),
        decodeComplete = { d, r -> d.copy(packageName = r.string("packageName", d.packageName)) },
        newGenerator = { KotlinGenerator(it) },
    )

    private val php = LanguageBinding<PhpOptions, PhpPreset, PhpDependencyManager, PhpCompleteModelOptions>(
        language = ModelinaLanguage.PHP,
        defaults = PhpOptions(),
        presets = listOf(
            PresetSpec("description", listOf("PHP_DESCRIPTION_PRESET")) { phpDescriptionPreset() },
            PresetSpec("json-serializable", listOf("PHP_JSON_SERIALIZABLE_PRESET")) { phpJsonSerializablePreset() },
        ),
        decodeOptions = { d, r -> d.copy(indentation = r.indentation(d.indentation)) },
        withPresets = { o, presets, processor, logger -> o.copy(presets = presets, processorOptions = processor, logger = logger) },
        defaultComplete = PhpCompleteModelOptions(),
        decodeComplete = { d, r ->
            d.copy(
                namespace = r.string("namespace", d.namespace),
                declareStrictTypes = r.boolean("declareStrictTypes", d.declareStrictTypes),
            )
        },
        newGenerator = { PhpGenerator(it) },
    )

    private val python = LanguageBinding<PythonOptions, PythonPreset, PythonDependencyManager, PythonCompleteModelOptions>(
        language = ModelinaLanguage.PYTHON,
        defaults = PythonOptions(),
        presets = listOf(
            PresetSpec("data-class", listOf("PYTHON_DATACLASS_PRESET")) { pythonDataClassPreset() },
            PresetSpec("attrs", listOf("PYTHON_ATTRS_PRESET")) { pythonAttrsPreset() },
            PresetSpec("json-serializer", listOf("PYTHON_JSON_SERIALIZER_PRESET")) { pythonJsonSerializerPreset() },
            PresetSpec("pydantic", listOf("PYTHON_PYDANTIC_PRESET")) { pythonPydanticPreset() },
        ),
        decodeOptions = { d, r -> d.copy(indentation = r.indentation(d.indentation)) },
        withPresets = { o, presets, processor, logger -> o.copy(presets = presets, processorOptions = processor, logger = logger) },
        defaultComplete = PythonCompleteModelOptions(),
        decodeComplete = { d, r -> d.copy(packageName = r.string("packageName", d.packageName)) },
        newGenerator = { PythonGenerator(it) },
    )

    private val rust = LanguageBinding<RustOptions, RustPreset, RustDependencyManager, RustCompleteModelOptions>(
        language = ModelinaLanguage.RUST,
        defaults = RustOptions(),
        presets = listOf(
            PresetSpec("common", listOf("RUST_COMMON_PRESET")) { r ->
                val d = RustCommonPresetOptions()
                rustCommonPreset(RustCommonPresetOptions(r.boolean("implementDefault", d.implementDefault), r.boolean("implementNew", d.implementNew)))
            },
        ),
        decodeOptions = { d, r -> d.copy(indentation = r.indentation(d.indentation)) },
        withPresets = { o, presets, processor, logger -> o.copy(presets = presets, processorOptions = processor, logger = logger) },
        defaultComplete = RustCompleteModelOptions(),
        decodeComplete = { d, r ->
            d.copy(
                supportFiles = r.boolean("supportFiles", d.supportFiles),
                packageOptions = r.obj("package") { p ->
                    val pd = d.packageOptions
                    RustPackageOptions(
                        packageName = p.string("packageName", pd.packageName),
                        packageVersion = p.string("packageVersion", pd.packageVersion),
                        authors = p.stringList("authors", pd.authors),
                        homepage = p.string("homepage", pd.homepage),
                        repository = p.string("repository", pd.repository),
                        license = p.string("license", pd.license),
                        description = p.string("description", pd.description),
                        edition = p.string("edition", pd.edition),
                        packageFeatures = p.enumList("packageFeatures", pd.packageFeatures, RustPackageFeatures.entries.toTypedArray()),
                    )
                } ?: d.packageOptions,
            )
        },
        newGenerator = { RustGenerator(it) },
        packageWriter = LanguageBinding.PackageWriter(
            write = { g, input, dir, co, writer -> (g as RustGenerator).writeToPackage(input, dir, co, writer) },
            writeResolving = { g, input, dir, co, base -> (g as RustGenerator).generateToPackageResolvingRefs(input, dir, co, base) },
        ),
    )

    private val scala = LanguageBinding<ScalaOptions, ScalaPreset, ScalaDependencyManager, ScalaCompleteModelOptions>(
        language = ModelinaLanguage.SCALA,
        defaults = ScalaOptions(),
        presets = listOf(
            PresetSpec("description", listOf("SCALA_DESCRIPTION_PRESET")) { scalaDescriptionPreset() },
        ),
        decodeOptions = { d, r ->
            d.copy(
                indentation = r.indentation(d.indentation),
                collectionType = r.enum<ScalaCollectionType>("collectionType", d.collectionType),
            )
        },
        withPresets = { o, presets, processor, logger -> o.copy(presets = presets, processorOptions = processor, logger = logger) },
        defaultComplete = ScalaCompleteModelOptions(),
        decodeComplete = { d, r -> d.copy(packageName = r.string("packageName", d.packageName)) },
        newGenerator = { ScalaGenerator(it) },
    )

    private val all: Map<ModelinaLanguage, LanguageBinding<*, *, *, *>> = listOf(
        typescript, csharp, go, java, javascript, dart, python, rust, kotlin, php, cplusplus, scala,
    ).associateBy { it.language }

    fun of(language: ModelinaLanguage): LanguageBinding<*, *, *, *> = all.getValue(language)
}
