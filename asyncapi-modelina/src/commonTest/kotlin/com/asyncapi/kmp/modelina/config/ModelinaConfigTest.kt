package com.asyncapi.kmp.modelina.config

import com.asyncapi.kmp.modelina.generators.blood.BloodOptions
import com.asyncapi.kmp.modelina.generators.cplusplus.CplusplusOptions
import com.asyncapi.kmp.modelina.generators.csharp.CSharpOptions
import com.asyncapi.kmp.modelina.generators.dart.DartOptions
import com.asyncapi.kmp.modelina.generators.go.GoOptions
import com.asyncapi.kmp.modelina.generators.java.JavaOptions
import com.asyncapi.kmp.modelina.generators.javascript.JavaScriptOptions
import com.asyncapi.kmp.modelina.generators.kotlin.KotlinOptions
import com.asyncapi.kmp.modelina.generators.php.PhpOptions
import com.asyncapi.kmp.modelina.generators.python.PythonOptions
import com.asyncapi.kmp.modelina.generators.rust.RustOptions
import com.asyncapi.kmp.modelina.generators.scala.ScalaOptions
import com.asyncapi.kmp.modelina.generators.typescript.TsMapType
import com.asyncapi.kmp.modelina.generators.typescript.TsModelType
import com.asyncapi.kmp.modelina.generators.typescript.TypeScriptOptions
import com.asyncapi.kmp.modelina.generators.Indentation
import com.asyncapi.kmp.modelina.metamodel.JsonSchemaOptions
import com.asyncapi.kmp.modelina.metamodel.ProcessorOptions
import com.asyncapi.kmp.modelina.util.IndentationTypes
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ModelinaConfigTest {
    private fun errorsOf(value: Any?): String =
        assertFailsWith<ModelinaConfigException> { ModelinaConfig.fromMap(value) }.message!!

    private fun config(language: String, vararg entries: Pair<String, Any?>): Map<String, Any?> =
        mapOf("language" to language) + entries

    @Test
    fun `an empty options map gives the default options of every language`() {
        val expected: Map<ModelinaLanguage, Any> = mapOf(
            ModelinaLanguage.TYPESCRIPT to TypeScriptOptions(),
            ModelinaLanguage.CSHARP to CSharpOptions(),
            ModelinaLanguage.GO to GoOptions(),
            ModelinaLanguage.JAVA to JavaOptions(),
            ModelinaLanguage.JAVASCRIPT to JavaScriptOptions(),
            ModelinaLanguage.DART to DartOptions(),
            ModelinaLanguage.PYTHON to PythonOptions(),
            ModelinaLanguage.RUST to RustOptions(),
            ModelinaLanguage.KOTLIN to KotlinOptions(),
            ModelinaLanguage.PHP to PhpOptions(),
            ModelinaLanguage.CPLUSPLUS to CplusplusOptions(),
            ModelinaLanguage.SCALA to ScalaOptions(),
            ModelinaLanguage.BLOOD to BloodOptions(),
        )
        assertEquals(ModelinaLanguage.entries.toSet(), expected.keys)
        for ((language, options) in expected) {
            for (config in listOf(ModelinaConfig(language), ModelinaConfig.fromMap(mapOf("language" to language.id, "options" to emptyMap<String, Any?>())))) {
                val errors = ConfigErrors()
                val plan = LanguageBindings.of(language).plan(config, errors)
                assertEquals(emptyList(), errors.list, language.id)
                assertEquals(options, plan!!.options, "$language: empty options map != ${options::class.simpleName}()")
            }
        }
    }

    @Test
    fun `language defaults that differ are kept`() {
        // Kotlin and Rust indent with 4 spaces; setting only the type keeps the language default size
        val kotlin = LanguageBindings.of(ModelinaLanguage.KOTLIN).plan(
            ModelinaConfig(ModelinaLanguage.KOTLIN, mapOf("indentation" to mapOf("type" to "tabs"))), ConfigErrors(),
        )!!
        assertEquals(KotlinOptions(indentation = Indentation(IndentationTypes.TABS, 4)), kotlin.options)
    }

    @Test
    fun `options are decoded into the options data class`() {
        val config = ModelinaConfig.fromMap(
            config(
                "typescript",
                "options" to mapOf(
                    "modelType" to "interface",
                    "mapType" to "indexedObject",
                    "indentation" to mapOf("type" to "tabs", "size" to 1),
                    "rawPropertyNames" to true,
                ),
                "processor" to mapOf("jsonSchema" to mapOf("allowInheritance" to true), "avro" to true),
            ),
        )
        val plan = LanguageBindings.of(config.language).plan(config, ConfigErrors())!!
        val options = plan.options as TypeScriptOptions
        assertEquals(TsModelType.INTERFACE, options.modelType)
        assertEquals(TsMapType.INDEXED_OBJECT, options.mapType)
        assertEquals(Indentation(IndentationTypes.TABS, 1), options.indentation)
        assertEquals(true, options.rawPropertyNames)
        assertEquals(ProcessorOptions(jsonSchema = JsonSchemaOptions(allowInheritance = true), avro = true), options.processorOptions)
    }

    @Test
    fun `enum values ignore case, dash and underscore, and presets may be bare names or aliases`() {
        val config = ModelinaConfig.fromMap(
            config(
                "golang",
                "options" to mapOf("indentation" to mapOf("type" to "TABS")),
                "presets" to listOf("common", mapOf("name" to "GO_DESCRIPTION_PRESET")),
            ),
        )
        assertEquals(ModelinaLanguage.GO, config.language)
        assertEquals(listOf(PresetConfig("common"), PresetConfig("GO_DESCRIPTION_PRESET")), config.presets)
    }

    @Test
    fun `toMap is the inverse of fromMap`() {
        val map = config(
            "rust",
            "completeOptions" to mapOf("supportFiles" to false),
            "fileOptions" to mapOf("asPackage" to true),
            "presets" to listOf(mapOf("name" to "common", "options" to mapOf("implementNew" to false))),
        )
        val config = ModelinaConfig.fromMap(map)
        assertEquals(map, config.toMap())
        assertEquals(config, ModelinaConfig.fromMap(config.toMap()))
    }

    @Test
    fun `a config that is not an object is rejected`() {
        assertEquals("config: expected object (got string)", errorsOf("typescript"))
        assertEquals("config: expected object (got null)", errorsOf(null))
    }

    @Test
    fun `language is required and must be known`() {
        assertEquals("language: required", errorsOf(emptyMap<String, Any?>()))
        assertEquals("language: expected string", errorsOf(mapOf("language" to 3)))
        assertEquals(
            "language: unknown language 'cobol' (expected one of: typescript, csharp, go, java, javascript, dart, python, rust, kotlin, php, cplusplus, scala, blood)",
            errorsOf(mapOf("language" to "cobol")),
        )
    }

    @Test
    fun `unknown top level keys are rejected`() {
        assertEquals(
            "foo: unknown key (allowed: language, options, completeOptions, fileOptions, presets, processor)",
            errorsOf(config("java", "foo" to 1)),
        )
    }

    @Test
    fun `unknown generator options are rejected with the allowed ones`() {
        assertEquals(
            "options.bar: unknown key (allowed: indentation, modelType, enumType, mapType, moduleSystem, useJavascriptReservedKeywords, rawPropertyNames)",
            errorsOf(config("typescript", "options" to mapOf("bar" to 1))),
        )
        assertEquals(
            "options.modelType: unknown key (allowed: indentation, namespace)",
            errorsOf(config("cplusplus", "options" to mapOf("modelType" to "class"))),
        )
    }

    @Test
    fun `option values of the wrong type are rejected`() {
        assertEquals(
            "options.modelType: expected one of: class, interface",
            errorsOf(config("typescript", "options" to mapOf("modelType" to "struct"))),
        )
        assertEquals(
            "options.mapType: expected one of: indexedObject, map, record",
            errorsOf(config("typescript", "options" to mapOf("mapType" to 1))),
        )
        assertEquals(
            "options.rawPropertyNames: expected boolean",
            errorsOf(config("typescript", "options" to mapOf("rawPropertyNames" to "yes"))),
        )
        assertEquals(
            "options.indentation.size: expected integer",
            errorsOf(config("go", "options" to mapOf("indentation" to mapOf("size" to 2.5)))),
        )
        assertEquals(
            "options.indentation: expected object (got string)",
            errorsOf(config("go", "options" to mapOf("indentation" to "tabs"))),
        )
        assertEquals("options: expected object (got list)", errorsOf(config("go", "options" to listOf(1))))
        assertEquals(
            "options.unionAnyModelName: expected string",
            errorsOf(config("go", "options" to mapOf("unionAnyModelName" to true))),
        )
    }

    @Test
    fun `unknown presets are rejected with the available ones`() {
        assertEquals(
            "presets[0].name: unknown preset 'foo' for typescript (available: common, description)",
            errorsOf(config("typescript", "presets" to listOf("foo"))),
        )
        assertEquals(
            "presets[0].name: unknown preset 'common' for cplusplus (available: none)",
            errorsOf(config("cplusplus", "presets" to listOf("common"))),
        )
    }

    @Test
    fun `preset options are validated`() {
        assertEquals(
            "presets[1].options.marshalling: expected boolean",
            errorsOf(
                config(
                    "typescript",
                    "presets" to listOf("description", mapOf("name" to "common", "options" to mapOf("marshalling" to "yes"))),
                ),
            ),
        )
        assertEquals(
            "presets[0].options.foo: unknown key (allowed: marshalling, example)",
            errorsOf(config("typescript", "presets" to listOf(mapOf("name" to "common", "options" to mapOf("foo" to true))))),
        )
        assertEquals(
            "presets[0].options.foo: unknown key (no options)",
            errorsOf(config("typescript", "presets" to listOf(mapOf("name" to "description", "options" to mapOf("foo" to true))))),
        )
        assertEquals("presets[0].name: required", errorsOf(config("typescript", "presets" to listOf(mapOf("options" to emptyMap<String, Any?>())))))
        assertEquals("presets[0]: expected preset name or object", errorsOf(config("typescript", "presets" to listOf(3))))
        assertEquals("presets: expected list", errorsOf(config("typescript", "presets" to "common")))
        assertEquals(
            "presets[0].options: expected object (got string)",
            errorsOf(config("typescript", "presets" to listOf(mapOf("name" to "common", "options" to "x")))),
        )
    }

    @Test
    fun `complete, file and processor options are validated`() {
        assertEquals(
            "completeOptions.exportType: expected one of: named, default",
            errorsOf(config("typescript", "completeOptions" to mapOf("exportType" to "both"))),
        )
        assertEquals(
            "completeOptions.x: unknown key (no options)",
            errorsOf(config("cplusplus", "completeOptions" to mapOf("x" to 1))),
        )
        assertEquals(
            "completeOptions.package.packageFeatures[0]: expected one of: json",
            errorsOf(config("rust", "completeOptions" to mapOf("package" to mapOf("packageFeatures" to listOf("xml"))))),
        )
        assertEquals(
            "completeOptions.package.authors[1]: expected string",
            errorsOf(config("rust", "completeOptions" to mapOf("package" to mapOf("authors" to listOf("a", 1))))),
        )
        assertEquals(
            "fileOptions.asPackage: only supported for rust and blood",
            errorsOf(config("java", "fileOptions" to mapOf("asPackage" to true))),
        )
        assertEquals(
            "fileOptions.asPackage: expected boolean",
            errorsOf(config("rust", "fileOptions" to mapOf("asPackage" to 1))),
        )
        assertEquals(
            "processor.jsonSchema.allowInheritance: expected boolean",
            errorsOf(config("java", "processor" to mapOf("jsonSchema" to mapOf("allowInheritance" to "x")))),
        )
        assertEquals(
            "processor.openapi.foo: unknown key (allowed: includeComponentSchemas)\nprocessor.avro: expected boolean",
            errorsOf(config("java", "processor" to mapOf("avro" to 1, "openapi" to mapOf("foo" to 1)))),
        )
    }

    @Test
    fun `every error is reported at once`() {
        val e = assertFailsWith<ModelinaConfigException> {
            ModelinaConfig.fromMap(
                config(
                    "typescript",
                    "options" to mapOf("modelType" to "x", "rawPropertyNames" to 1),
                    "presets" to listOf("nope"),
                ),
            )
        }
        assertEquals(
            listOf(
                ConfigError("options.modelType", "expected one of: class, interface"),
                ConfigError("options.rawPropertyNames", "expected boolean"),
                ConfigError("presets[0].name", "unknown preset 'nope' for typescript (available: common, description)"),
            ),
            e.errors,
        )
    }

    @Test
    fun `directly built configs are validated by validate`() {
        ModelinaConfig(ModelinaLanguage.JAVA, presets = listOf(PresetConfig("jackson"))).validate()
        val e = assertFailsWith<ModelinaConfigException> {
            ModelinaConfig(ModelinaLanguage.JAVA, options = mapOf("x" to 1)).validate()
        }
        assertEquals(listOf("options.x"), e.errors.map { it.path })
    }

    @Test
    fun `language ids`() {
        assertEquals(ModelinaLanguage.GO, ModelinaLanguage.fromId("golang"))
        assertEquals(ModelinaLanguage.CPLUSPLUS, ModelinaLanguage.fromId("CPlusPlus"))
        assertEquals(null, ModelinaLanguage.fromId("c++"))
    }
}
