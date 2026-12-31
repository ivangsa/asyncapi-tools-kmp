package com.asyncapi.kmp.modelina.config

import com.asyncapi.kmp.modelina.generators.cplusplus.CplusplusGenerator
import com.asyncapi.kmp.modelina.generators.cplusplus.CplusplusOptions
import com.asyncapi.kmp.modelina.generators.csharp.CSharpGenerator
import com.asyncapi.kmp.modelina.generators.csharp.CSharpOptions
import com.asyncapi.kmp.modelina.generators.csharp.csharpCommonPreset
import com.asyncapi.kmp.modelina.generators.csharp.csharpJsonSerializerPreset
import com.asyncapi.kmp.modelina.generators.csharp.csharpNewtonsoftSerializerPreset
import com.asyncapi.kmp.modelina.generators.dart.DartGenerator
import com.asyncapi.kmp.modelina.generators.dart.DartOptions
import com.asyncapi.kmp.modelina.generators.dart.dartJsonSerializablePreset
import com.asyncapi.kmp.modelina.generators.go.GoGenerator
import com.asyncapi.kmp.modelina.generators.go.GoOptions
import com.asyncapi.kmp.modelina.generators.go.goCommonPreset
import com.asyncapi.kmp.modelina.generators.go.goDescriptionPreset
import com.asyncapi.kmp.modelina.generators.java.JavaGenerator
import com.asyncapi.kmp.modelina.generators.java.JavaOptions
import com.asyncapi.kmp.modelina.generators.java.javaCommonPreset
import com.asyncapi.kmp.modelina.generators.java.javaConstraintsPreset
import com.asyncapi.kmp.modelina.generators.java.javaDescriptionPreset
import com.asyncapi.kmp.modelina.generators.java.javaJacksonPreset
import com.asyncapi.kmp.modelina.generators.javascript.JavaScriptGenerator
import com.asyncapi.kmp.modelina.generators.javascript.JavaScriptOptions
import com.asyncapi.kmp.modelina.generators.javascript.javaScriptCommonPreset
import com.asyncapi.kmp.modelina.generators.kotlin.KotlinGenerator
import com.asyncapi.kmp.modelina.generators.kotlin.KotlinOptions
import com.asyncapi.kmp.modelina.generators.kotlin.kotlinConstraintsPreset
import com.asyncapi.kmp.modelina.generators.kotlin.kotlinDescriptionPreset
import com.asyncapi.kmp.modelina.generators.php.PhpGenerator
import com.asyncapi.kmp.modelina.generators.php.PhpOptions
import com.asyncapi.kmp.modelina.generators.php.phpDescriptionPreset
import com.asyncapi.kmp.modelina.generators.php.phpJsonSerializablePreset
import com.asyncapi.kmp.modelina.generators.python.PythonGenerator
import com.asyncapi.kmp.modelina.generators.python.PythonOptions
import com.asyncapi.kmp.modelina.generators.python.pythonAttrsPreset
import com.asyncapi.kmp.modelina.generators.python.pythonDataClassPreset
import com.asyncapi.kmp.modelina.generators.python.pythonJsonSerializerPreset
import com.asyncapi.kmp.modelina.generators.python.pythonPydanticPreset
import com.asyncapi.kmp.modelina.generators.rust.RustGenerator
import com.asyncapi.kmp.modelina.generators.rust.RustOptions
import com.asyncapi.kmp.modelina.generators.rust.rustCommonPreset
import com.asyncapi.kmp.modelina.generators.scala.ScalaGenerator
import com.asyncapi.kmp.modelina.generators.scala.ScalaOptions
import com.asyncapi.kmp.modelina.generators.scala.scalaDescriptionPreset
import com.asyncapi.kmp.modelina.generators.typescript.TypeScriptGenerator
import com.asyncapi.kmp.modelina.generators.typescript.TypeScriptOptions
import com.asyncapi.kmp.modelina.generators.typescript.typeScriptCommonPreset
import com.asyncapi.kmp.modelina.generators.typescript.typeScriptDescriptionPreset
import com.asyncapi.kmp.modelina.metamodel.OutputModel
import com.asyncapi.kmp.modelina.testing.parseJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

/**
 * Registry completeness: [factories] lists every built-in preset factory of the module (one row each), with the
 * canonical name and upstream alias it must have. The registry must offer exactly these names, and a preset built by
 * name must render the same as the factory called directly.
 */
class ModelinaPresetsTest {
    private class Row(
        val language: ModelinaLanguage,
        val name: String,
        val alias: String,
        /** Generates [input] with the preset built by the Kotlin factory itself. */
        val direct: (Any?) -> List<OutputModel>,
    )

    private val factories = listOf(
        Row(ModelinaLanguage.TYPESCRIPT, "common", "TS_COMMON_PRESET") { TypeScriptGenerator(TypeScriptOptions(presets = listOf(typeScriptCommonPreset()))).generate(it) },
        Row(ModelinaLanguage.TYPESCRIPT, "description", "TS_DESCRIPTION_PRESET") { TypeScriptGenerator(TypeScriptOptions(presets = listOf(typeScriptDescriptionPreset()))).generate(it) },
        Row(ModelinaLanguage.CSHARP, "common", "CSHARP_COMMON_PRESET") { CSharpGenerator(CSharpOptions(presets = listOf(csharpCommonPreset()))).generate(it) },
        Row(ModelinaLanguage.CSHARP, "json-serializer", "CSHARP_JSON_SERIALIZER_PRESET") { CSharpGenerator(CSharpOptions(presets = listOf(csharpJsonSerializerPreset()))).generate(it) },
        Row(ModelinaLanguage.CSHARP, "newtonsoft-serializer", "CSHARP_NEWTONSOFT_SERIALIZER_PRESET") { CSharpGenerator(CSharpOptions(presets = listOf(csharpNewtonsoftSerializerPreset()))).generate(it) },
        Row(ModelinaLanguage.DART, "json-serializable", "DART_JSON_PRESET") { DartGenerator(DartOptions(presets = listOf(dartJsonSerializablePreset()))).generate(it) },
        Row(ModelinaLanguage.GO, "common", "GO_COMMON_PRESET") { GoGenerator(GoOptions(presets = listOf(goCommonPreset()))).generate(it) },
        Row(ModelinaLanguage.GO, "description", "GO_DESCRIPTION_PRESET") { GoGenerator(GoOptions(presets = listOf(goDescriptionPreset()))).generate(it) },
        Row(ModelinaLanguage.JAVA, "common", "JAVA_COMMON_PRESET") { JavaGenerator(JavaOptions(presets = listOf(javaCommonPreset()))).generate(it) },
        Row(ModelinaLanguage.JAVA, "constraints", "JAVA_CONSTRAINTS_PRESET") { JavaGenerator(JavaOptions(presets = listOf(javaConstraintsPreset()))).generate(it) },
        Row(ModelinaLanguage.JAVA, "description", "JAVA_DESCRIPTION_PRESET") { JavaGenerator(JavaOptions(presets = listOf(javaDescriptionPreset()))).generate(it) },
        Row(ModelinaLanguage.JAVA, "jackson", "JAVA_JACKSON_PRESET") { JavaGenerator(JavaOptions(presets = listOf(javaJacksonPreset()))).generate(it) },
        Row(ModelinaLanguage.JAVASCRIPT, "common", "JS_COMMON_PRESET") { JavaScriptGenerator(JavaScriptOptions(presets = listOf(javaScriptCommonPreset()))).generate(it) },
        Row(ModelinaLanguage.KOTLIN, "constraints", "KOTLIN_CONSTRAINTS_PRESET") { KotlinGenerator(KotlinOptions(presets = listOf(kotlinConstraintsPreset()))).generate(it) },
        Row(ModelinaLanguage.KOTLIN, "description", "KOTLIN_DESCRIPTION_PRESET") { KotlinGenerator(KotlinOptions(presets = listOf(kotlinDescriptionPreset()))).generate(it) },
        Row(ModelinaLanguage.PHP, "description", "PHP_DESCRIPTION_PRESET") { PhpGenerator(PhpOptions(presets = listOf(phpDescriptionPreset()))).generate(it) },
        Row(ModelinaLanguage.PHP, "json-serializable", "PHP_JSON_SERIALIZABLE_PRESET") { PhpGenerator(PhpOptions(presets = listOf(phpJsonSerializablePreset()))).generate(it) },
        Row(ModelinaLanguage.PYTHON, "data-class", "PYTHON_DATACLASS_PRESET") { PythonGenerator(PythonOptions(presets = listOf(pythonDataClassPreset()))).generate(it) },
        Row(ModelinaLanguage.PYTHON, "attrs", "PYTHON_ATTRS_PRESET") { PythonGenerator(PythonOptions(presets = listOf(pythonAttrsPreset()))).generate(it) },
        Row(ModelinaLanguage.PYTHON, "json-serializer", "PYTHON_JSON_SERIALIZER_PRESET") { PythonGenerator(PythonOptions(presets = listOf(pythonJsonSerializerPreset()))).generate(it) },
        Row(ModelinaLanguage.PYTHON, "pydantic", "PYTHON_PYDANTIC_PRESET") { PythonGenerator(PythonOptions(presets = listOf(pythonPydanticPreset()))).generate(it) },
        Row(ModelinaLanguage.RUST, "common", "RUST_COMMON_PRESET") { RustGenerator(RustOptions(presets = listOf(rustCommonPreset()))).generate(it) },
        Row(ModelinaLanguage.SCALA, "description", "SCALA_DESCRIPTION_PRESET") { ScalaGenerator(ScalaOptions(presets = listOf(scalaDescriptionPreset()))).generate(it) },
    )

    private val input: Any? = parseJson(
        """{"${'$'}id":"Pet","description":"A pet","type":"object","required":["name"],"properties":{"name":{"type":"string","description":"Its name","minLength":1},"age":{"type":"integer","minimum":0},"kind":{"enum":["cat","dog"]}}}""",
    )

    @Test
    fun `the registry offers exactly the built-in preset factories`() {
        for (language in ModelinaLanguage.entries - ModelinaLanguage.BLOOD) { // BloodConfigTest
            assertEquals(
                factories.filter { it.language == language }.map { it.name }.sorted(),
                ModelinaPresets.names(language).sorted(),
                "preset names of ${language.id}",
            )
        }
        assertEquals(23, factories.size)
    }

    @Test
    fun `every factory is reachable by name and by upstream alias and renders the same`() {
        for (row in factories) {
            val expected = row.direct(input).map { it.result }
            assertEquals(row.name, ModelinaPresets.canonicalName(row.language, row.name))
            assertEquals(row.name, ModelinaPresets.canonicalName(row.language, row.alias))
            assertEquals(listOf(row.alias), ModelinaPresets.aliases(row.language, row.name))
            for (name in listOf(row.name, row.alias)) {
                val config = ModelinaConfig(row.language, presets = listOf(PresetConfig(name)))
                val actual = ModelinaRunner.generate(config, input).map { it.result }
                assertEquals(expected, actual, "${row.language.id} preset $name")
            }
            assertNotNull(expected.firstOrNull())
        }
    }

    @Test
    fun `typed preset options reach the preset`() {
        val on = ModelinaRunner.generate(
            ModelinaConfig(ModelinaLanguage.TYPESCRIPT, presets = listOf(PresetConfig("common", mapOf("marshalling" to true)))),
            input,
        ).joinToString { it.result }
        val off = ModelinaRunner.generate(ModelinaConfig(ModelinaLanguage.TYPESCRIPT, presets = listOf(PresetConfig("common"))), input).joinToString { it.result }
        assertEquals(true, "marshal()" in on)
        assertEquals(false, "marshal()" in off)
    }

    @Test
    fun `C++ has no built-in presets`() {
        assertEquals(emptyList(), ModelinaPresets.names(ModelinaLanguage.CPLUSPLUS))
        assertEquals(CplusplusGenerator(CplusplusOptions()).generate(input).map { it.result }, ModelinaRunner.generate(ModelinaConfig(ModelinaLanguage.CPLUSPLUS), input).map { it.result })
    }
}
