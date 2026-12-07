package com.asyncapi.kmp.modelina.generators.java

import com.asyncapi.kmp.modelina.generators.Indentation
import com.asyncapi.kmp.modelina.input.AvroSchemaInputProcessor
import com.asyncapi.kmp.modelina.metamodel.JsonSchemaOptions
import com.asyncapi.kmp.modelina.metamodel.OpenApiOptions
import com.asyncapi.kmp.modelina.metamodel.ProcessorOptions
import com.asyncapi.kmp.modelina.testing.Golden
import com.asyncapi.kmp.modelina.testing.GoldenModel
import com.asyncapi.kmp.modelina.testing.TestPaths
import com.asyncapi.kmp.modelina.testing.assertMatchesGolden
import com.asyncapi.kmp.modelina.testing.listFiles
import com.asyncapi.kmp.modelina.testing.parseAsyncApi
import com.asyncapi.kmp.modelina.testing.parseAsyncApiFile
import com.asyncapi.kmp.modelina.testing.readJsonFile
import com.asyncapi.kmp.modelina.testing.readTextFileLf
import com.asyncapi.kmp.modelina.testing.toPlain
import com.asyncapi.kmp.modelina.util.IndentationTypes
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.test.fail
import kotlin.time.Duration.Companion.minutes

/**
 * Runs every Java oracle golden under `oracle/goldens/` (all groups: java, examples, asyncapi, ...) (D10).
 * Skipped (counted): other generators. AsyncAPI inputs run end-to-end through the KMP parser ([parseAsyncApi], D10);
 * Avro input and AsyncAPI documents run with the Avro opt-in (D3, D22: upstream default).
 * Unknown options or presets fail, so cases never pass by ignoring a setting.
 */
class JavaGoldensTest {
    @Test
    fun `every Java golden matches`() = runTest(timeout = 10.minutes) {
        val skipped = mutableListOf<String>()
        val failures = mutableListOf<String>()
        var passed = 0
        for (case in caseFiles("")) {
            val golden = Golden.load(case)
            val skipReason = skipReason(golden.caseJson)
            if (skipReason != null) {
                skipped += "$case ($skipReason)"
                continue
            }
            try {
                assertMatchesGolden(golden, generate(golden.caseJson))
                passed++
            } catch (e: Throwable) {
                failures += "$case: ${e.message?.take(2000)}"
            }
        }
        println("Java goldens: $passed passed, ${failures.size} failed, ${skipped.count { "generator" !in it }} skipped")
        skipped.filter { "generator" !in it }.forEach { println("  skipped $it") }
        if (failures.isNotEmpty()) fail("${failures.size} golden(s) differ:\n" + failures.joinToString("\n\n"))
        assertTrue(passed > 0, "no Java golden ran")
    }

    /** Case paths relative to `oracle/cases` that have a golden. */
    private fun caseFiles(dir: String): List<String> = listFiles("${TestPaths.ORACLE_DIR}/goldens/$dir").flatMap { name ->
        val path = if (dir.isEmpty()) name else "$dir/$name"
        when {
            name.endsWith(".json") -> listOf(path)
            '.' !in name -> caseFiles(path)
            else -> emptyList()
        }
    }

    private fun skipReason(case: JsonObject): String? {
        val generator = case["generator"]?.jsonPrimitive?.content
        if (generator != "java") return "generator $generator"
        val unported = case["presets"]?.jsonArray?.map { it.jsonObject["name"]!!.jsonPrimitive.content }?.firstOrNull { it in UNPORTED_PRESETS }
        if (unported != null) return "preset $unported (${UNPORTED_PRESETS[unported]})"
        if (isAsyncApi(case)) return null
        val inputFile = case["inputFile"]?.jsonPrimitive?.content
        if (inputFile != null && (!(inputFile.endsWith(".json") || inputFile.endsWith(".avsc")) || case["inputUri"]?.jsonPrimitive?.boolean == true)) {
            return "input file $inputFile"
        }
        return null
    }

    private fun input(case: JsonObject): Any? = case["input"]?.toPlain()
        ?: readJsonFile("${TestPaths.REPO_DIR}/${case["inputFile"]!!.jsonPrimitive.content}").toPlain()

    /** AsyncAPI document: inline with an `asyncapi` key, or a YAML input file (the corpus has no JSON ones). */
    private fun isAsyncApi(case: JsonObject): Boolean {
        val inputFile = case["inputFile"]?.jsonPrimitive?.content
        if (inputFile != null) return inputFile.endsWith(".yml") || inputFile.endsWith(".yaml")
        return (case["input"] as? JsonObject)?.containsKey("asyncapi") == true
    }

    /** The case input through the KMP parser (map contract); `rewrittenVersion` as in `oracle/run.mjs` (D12). */
    private suspend fun asyncApiInput(case: JsonObject): Any? {
        val inputFile = case["inputFile"]?.jsonPrimitive?.content ?: return parseAsyncApi(case["input"].toString())
        val path = "${TestPaths.REPO_DIR}/$inputFile"
        var text = readTextFileLf(path)
        if (case["rewrittenVersion"]?.jsonPrimitive?.boolean == true) {
            text = text.replaceFirst(Regex("""(?m)^asyncapi:\s*['"]?3\.\d+\.\d+['"]?"""), "asyncapi: '3.0.0'")
        }
        return parseAsyncApiFile(path, text)
    }

    private suspend fun generate(case: JsonObject): List<GoldenModel> {
        val options = options(case["generatorOptions"]?.jsonObject ?: JsonObject(emptyMap()))
            .copy(presets = case["presets"]?.jsonArray?.map { preset(it.jsonObject) } ?: emptyList())
        val asyncApi = isAsyncApi(case)
        val input = if (asyncApi) asyncApiInput(case) else input(case)
        // upstream processes Avro (standalone and AsyncAPI payloads) by default; the port needs the opt-in (D3, D22)
        val avro = asyncApi || AvroSchemaInputProcessor().shouldProcess(input)
        val generator = JavaGenerator(if (avro) options.copy(processorOptions = options.processorOptions.copy(avro = true)) else options)
        val complete = case["completeModels"]?.jsonObject
        val models = if (complete == null) {
            generator.generateResolvingRefs(input)
        } else {
            generator.generateCompleteModelsResolvingRefs(input, completeOptions(complete))
        }
        return models.map { GoldenModel(it.modelName, it.result, it.dependencies) }
    }

    private fun options(json: JsonObject): JavaOptions {
        var options = JavaOptions()
        for ((key, value) in json) {
            options = when (key) {
                "collectionType" -> options.copy(
                    collectionType = enumValue(value, "List" to JavaCollectionType.LIST, "Array" to JavaCollectionType.ARRAY),
                )
                "modelType" -> options.copy(modelType = enumValue(value, "class" to JavaModelType.CLASS, "record" to JavaModelType.RECORD))
                "useModelNameAsConstForDiscriminatorProperty" ->
                    options.copy(useModelNameAsConstForDiscriminatorProperty = value.jsonPrimitive.boolean)
                "useOptionalForNullableProperties" -> options.copy(useOptionalForNullableProperties = value.jsonPrimitive.boolean)
                "indentation" -> options.copy(indentation = indentation(value.jsonObject))
                "processorOptions" -> options.copy(processorOptions = processorOptions(value.jsonObject))
                else -> fail("unsupported Java option $key")
            }
        }
        return options
    }

    private fun indentation(json: JsonObject): Indentation {
        var indentation = Indentation()
        for ((key, value) in json) {
            indentation = when (key) {
                "type" -> indentation.copy(type = enumValue(value, "spaces" to IndentationTypes.SPACES, "tabs" to IndentationTypes.TABS))
                "size" -> indentation.copy(size = value.jsonPrimitive.int)
                else -> fail("unsupported indentation option $key")
            }
        }
        return indentation
    }

    private fun processorOptions(json: JsonObject): ProcessorOptions {
        var options = ProcessorOptions()
        for ((key, value) in json) {
            options = when (key) {
                "jsonSchema" -> options.copy(jsonSchema = jsonSchemaOptions(value.jsonObject, options.jsonSchema))
                // upstream deprecated `interpreter` options = the JSON Schema ones (dropped in the port, R.005)
                "interpreter" -> options.copy(jsonSchema = jsonSchemaOptions(value.jsonObject, options.jsonSchema))
                "openapi" -> options.copy(openapi = openApiOptions(value.jsonObject))
                else -> fail("unsupported processor option $key")
            }
        }
        return options
    }

    private fun openApiOptions(json: JsonObject): OpenApiOptions {
        var options = OpenApiOptions()
        for ((key, value) in json) {
            options = when (key) {
                "includeComponentSchemas" -> options.copy(includeComponentSchemas = value.jsonPrimitive.boolean)
                else -> fail("unsupported OpenAPI option $key")
            }
        }
        return options
    }

    private fun jsonSchemaOptions(json: JsonObject, initial: JsonSchemaOptions): JsonSchemaOptions {
        var options = initial
        for ((key, value) in json) {
            options = when (key) {
                "allowInheritance" -> options.copy(allowInheritance = value.jsonPrimitive.boolean)
                "ignoreAdditionalProperties" -> options.copy(ignoreAdditionalProperties = value.jsonPrimitive.boolean)
                "ignoreAdditionalItems" -> options.copy(ignoreAdditionalItems = value.jsonPrimitive.boolean)
                "interpretSingleEnumAsConst" -> options.copy(interpretSingleEnumAsConst = value.jsonPrimitive.boolean)
                "propertyNameForAdditionalProperties" -> options.copy(propertyNameForAdditionalProperties = value.jsonPrimitive.content)
                // upstream default; caching is internal in the port (`InterpretContext`)
                "disableCache" -> if (value.jsonPrimitive.boolean) fail("unsupported disableCache = true") else options
                else -> fail("unsupported JSON Schema option $key")
            }
        }
        return options
    }

    private fun completeOptions(json: JsonObject): JavaCompleteModelOptions {
        var options = JavaCompleteModelOptions()
        for ((key, value) in json) {
            options = when (key) {
                "packageName" -> options.copy(packageName = value.jsonPrimitive.content)
                else -> fail("unsupported complete model option $key")
            }
        }
        return options
    }

    /** Built-in presets by upstream export name. */
    private fun preset(json: JsonObject): JavaPreset {
        val name = json["name"]!!.jsonPrimitive.content
        val options = json["options"]?.jsonObject ?: JsonObject(emptyMap())
        return when (name) {
            "JAVA_COMMON_PRESET" -> {
                var presetOptions = JavaCommonPresetOptions()
                for ((key, value) in options) {
                    presetOptions = when (key) {
                        "equal" -> presetOptions.copy(equal = value.jsonPrimitive.boolean)
                        "hashCode" -> presetOptions.copy(hashCode = value.jsonPrimitive.boolean)
                        "classToString" -> presetOptions.copy(classToString = value.jsonPrimitive.boolean)
                        "marshalling" -> presetOptions.copy(marshalling = value.jsonPrimitive.boolean)
                        else -> fail("unsupported $name option $key")
                    }
                }
                javaCommonPreset(presetOptions)
            }
            "JAVA_CONSTRAINTS_PRESET" -> {
                var presetOptions = JavaConstraintsPresetOptions()
                for ((key, value) in options) {
                    presetOptions = when (key) {
                        "useJakarta" -> presetOptions.copy(useJakarta = value.jsonPrimitive.boolean)
                        else -> fail("unsupported $name option $key")
                    }
                }
                javaConstraintsPreset(presetOptions)
            }
            "JAVA_DESCRIPTION_PRESET" -> {
                if (options.isNotEmpty()) fail("unsupported $name options")
                javaDescriptionPreset()
            }
            else -> fail("unsupported preset $name")
        }
    }

    private fun <E> enumValue(value: JsonElement, vararg values: Pair<String, E>): E {
        val text = value.jsonPrimitive.content
        return values.firstOrNull { it.first == text }?.second ?: fail("unsupported value $text")
    }

    private companion object {
        /** Presets of later tasks. */
        val UNPORTED_PRESETS = mapOf(
            "JAVA_JACKSON_PRESET" to "M4.012",
        )
    }
}
