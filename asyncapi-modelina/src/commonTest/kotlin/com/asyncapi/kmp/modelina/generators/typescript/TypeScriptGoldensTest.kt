package com.asyncapi.kmp.modelina.generators.typescript

import com.asyncapi.kmp.modelina.generators.Indentation
import com.asyncapi.kmp.modelina.input.AsyncApiOptions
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
import com.asyncapi.kmp.modelina.testing.readTextFileLf
import com.asyncapi.kmp.modelina.testing.readJsonFile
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

/**
 * Runs every TypeScript oracle golden under `oracle/goldens/` (all groups: typescript, examples, asyncapi, ...) (D10).
 * Skipped (counted): other generators (later phases) and non-JSON-Schema inputs not ported yet (OpenAPI/Swagger/Avro,
 * phase 3). AsyncAPI inputs run end-to-end through the KMP parser ([parseAsyncApi], D10).
 * Unknown options or presets fail, so cases never pass by ignoring a setting.
 */
class TypeScriptGoldensTest {
    @Test
    fun `every TypeScript golden matches`() = runTest {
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
        println("TypeScript goldens: $passed passed, ${failures.size} failed, ${skipped.size} skipped")
        skipped.forEach { println("  skipped $it") }
        if (failures.isNotEmpty()) fail("${failures.size} golden(s) differ:\n" + failures.joinToString("\n\n"))
        assertTrue(passed > 0, "no TypeScript golden ran")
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
        if (generator != "typescript") return "generator $generator"
        if (isAsyncApi(case)) return null
        val inputFile = case["inputFile"]?.jsonPrimitive?.content
        if (inputFile != null && (!inputFile.endsWith(".json") || case["inputUri"]?.jsonPrimitive?.boolean == true)) {
            return "input file $inputFile"
        }
        val input = input(case) as? Map<*, *> ?: return null
        for (key in listOf("openapi", "swagger")) if (key in input) return "$key input"
        val type = input["type"]
        if (type is String && type !in JSON_SCHEMA_TYPES) return "Avro input"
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
        // upstream always generates Avro payload models; KMP only on opt-in (D3)
        val generator = TypeScriptGenerator(
            if (asyncApi) options.copy(processorOptions = options.processorOptions.copy(asyncapi = AsyncApiOptions(includeAvroPayloads = true))) else options,
        )
        val input = if (asyncApi) asyncApiInput(case) else input(case)
        val complete = case["completeModels"]?.jsonObject
        val models = if (complete == null) {
            generator.generateResolvingRefs(input)
        } else {
            generator.generateCompleteModelsResolvingRefs(input, completeOptions(complete))
        }
        return models.map { GoldenModel(it.modelName, it.result, it.dependencies) }
    }

    private fun options(json: JsonObject): TypeScriptOptions {
        var options = TypeScriptOptions()
        for ((key, value) in json) {
            options = when (key) {
                "modelType" -> options.copy(modelType = enumValue(value, "class" to TsModelType.CLASS, "interface" to TsModelType.INTERFACE))
                "enumType" -> options.copy(enumType = enumValue(value, "enum" to TsEnumType.ENUM, "union" to TsEnumType.UNION))
                "mapType" -> options.copy(
                    mapType = enumValue(value, "indexedObject" to TsMapType.INDEXED_OBJECT, "map" to TsMapType.MAP, "record" to TsMapType.RECORD),
                )
                "moduleSystem" -> options.copy(moduleSystem = enumValue(value, "ESM" to TsModuleSystem.ESM, "CJS" to TsModuleSystem.CJS))
                "rawPropertyNames" -> options.copy(rawPropertyNames = value.jsonPrimitive.boolean)
                "useJavascriptReservedKeywords" -> options.copy(useJavascriptReservedKeywords = value.jsonPrimitive.boolean)
                "indentation" -> options.copy(indentation = indentation(value.jsonObject))
                "processorOptions" -> options.copy(processorOptions = processorOptions(value.jsonObject))
                else -> fail("unsupported TypeScript option $key")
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
                else -> fail("unsupported JSON Schema option $key")
            }
        }
        return options
    }

    private fun completeOptions(json: JsonObject): TypeScriptCompleteModelOptions {
        var options = TypeScriptCompleteModelOptions()
        for ((key, value) in json) {
            options = when (key) {
                "exportType" -> options.copy(exportType = enumValue(value, "named" to TsExportType.NAMED, "default" to TsExportType.DEFAULT))
                else -> fail("unsupported complete model option $key")
            }
        }
        return options
    }

    /** Built-in presets by upstream export name. */
    private fun preset(json: JsonObject): TypeScriptPreset {
        val name = json["name"]!!.jsonPrimitive.content
        val options = json["options"]?.jsonObject ?: JsonObject(emptyMap())
        return when (name) {
            "TS_COMMON_PRESET" -> {
                var presetOptions = TsCommonPresetOptions()
                for ((key, value) in options) {
                    presetOptions = when (key) {
                        "marshalling" -> presetOptions.copy(marshalling = value.jsonPrimitive.boolean)
                        "example" -> presetOptions.copy(example = value.jsonPrimitive.boolean)
                        else -> fail("unsupported $name option $key")
                    }
                }
                typeScriptCommonPreset(presetOptions)
            }
            "TS_DESCRIPTION_PRESET" -> {
                if (options.isNotEmpty()) fail("unsupported $name options")
                typeScriptDescriptionPreset()
            }
            else -> fail("unsupported preset $name")
        }
    }

    private fun <E> enumValue(value: JsonElement, vararg values: Pair<String, E>): E {
        val text = value.jsonPrimitive.content
        return values.firstOrNull { it.first == text }?.second ?: fail("unsupported value $text")
    }

    private companion object {
        val JSON_SCHEMA_TYPES = setOf("string", "number", "integer", "boolean", "object", "array", "null")
    }
}
