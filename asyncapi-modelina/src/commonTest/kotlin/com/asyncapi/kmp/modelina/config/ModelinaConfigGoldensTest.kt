package com.asyncapi.kmp.modelina.config

import com.asyncapi.kmp.modelina.testing.Golden
import com.asyncapi.kmp.modelina.testing.GoldenModel
import com.asyncapi.kmp.modelina.testing.TestPaths
import com.asyncapi.kmp.modelina.testing.assertMatchesGolden
import com.asyncapi.kmp.modelina.testing.parseAsyncApiFile
import com.asyncapi.kmp.modelina.testing.readJsonFile
import com.asyncapi.kmp.modelina.testing.toPlain
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

/**
 * A [ModelinaConfig] equivalent to the options/presets/complete options of an oracle case gives the golden (D10, D29).
 * The config is the case JSON itself: `generatorOptions` -> `options` (+ `processor`), `presets` as is (upstream
 * constant names are preset aliases), `completeModels` -> `completeOptions`. 1-3 cases per language, picked for
 * options and presets that the config supports.
 */
class ModelinaConfigGoldensTest {
    private val cases = listOf(
        "typescript/common-marshalling-example-pets.json",
        "typescript/complete-cjs-named-interface.json",
        "typescript/map-record.json",
        "typescript/description-common-order.json",
        "csharp/newtonsoft-record.json",
        "csharp/common-equal-only.json",
        "csharp/complete-namespace-tabs.json",
        "cplusplus/complete-custom-namespace.json",
        "cplusplus/namespace-type-prefix.json",
        "dart/json-preset-complete.json",
        "dart/indentation-tabs.json",
        "go/presets-combined-complete.json",
        "go/union-model-names.json",
        "java/features-record-list-presets.json",
        "java/spec-constraints-jakarta-when-configured.json",
        "java/pets-complete.json",
        "javascript/complete-esm-explicit.json",
        "javascript/common-all-pets.json",
        "kotlin/presets-combined-complete.json",
        "kotlin/constraints-jakarta.json",
        "php/presets-combined-complete.json",
        "php/complete-strict-types-explicit.json",
        "python/attrs.json",
        "python/pydantic-complete.json",
        "python/presets-combined-complete.json",
        "rust/common-default.json",
        "rust/complete-default.json",
        "scala/presets-combined-complete.json",
        "scala/collection-array.json",
        // AsyncAPI input through the KMP parser: processor.avro as the upstream default (D3, D22)
        "asyncapi/simple-java.json",
    )

    @Test
    fun `configs equal to oracle cases give the goldens`() = runTest(timeout = 10.minutes) {
        val languages = mutableSetOf<String>()
        for (case in cases) {
            val golden = Golden.load(case)
            val json = golden.caseJson
            val config = ModelinaConfig.fromMap(configOf(json))
            assertMatchesGolden(golden, ModelinaRunner.generateResolvingRefs(config, input(json)).map {
                GoldenModel(it.modelName, it.result, it.dependencies)
            })
            languages += config.language.id
        }
        assertEquals((ModelinaLanguage.entries - ModelinaLanguage.BLOOD).map { it.id }.toSet(), languages) // upstream has no Blood
    }

    @Test
    fun `the synchronous runner gives the same output`() = runTest {
        val golden = Golden.load("cplusplus/described-default.json")
        val config = ModelinaConfig.fromMap(configOf(golden.caseJson))
        assertMatchesGolden(golden, ModelinaRunner.generate(config, input(golden.caseJson)).map {
            GoldenModel(it.modelName, it.result, it.dependencies)
        })
        assertTrue(golden.models.isNotEmpty())
    }

    @Suppress("UNCHECKED_CAST")
    private fun configOf(case: JsonObject): Map<String, Any?> {
        val generatorOptions = (case["generatorOptions"]?.toPlain() as Map<String, Any?>?).orEmpty()
        val config = LinkedHashMap<String, Any?>()
        config["language"] = case["generator"]!!.jsonPrimitive.content
        config["options"] = generatorOptions - "processorOptions"
        val processor = (generatorOptions["processorOptions"] as Map<String, Any?>?).orEmpty().toMutableMap()
        if (isAsyncApi(case)) processor["avro"] = true
        if (processor.isNotEmpty()) config["processor"] = processor
        config["presets"] = case["presets"]?.toPlain() ?: emptyList<Any?>()
        case["completeModels"]?.let { config["completeOptions"] = it.toPlain() }
        return config
    }

    private fun isAsyncApi(case: JsonObject): Boolean =
        case["inputFile"]?.jsonPrimitive?.content?.let { it.endsWith(".yml") || it.endsWith(".yaml") } ?: false

    private suspend fun input(case: JsonObject): Any? {
        val file = case["inputFile"]?.jsonPrimitive?.content ?: return case["input"]!!.toPlain()
        val path = "${TestPaths.ORACLE_ROOT}/$file"
        if (isAsyncApi(case)) return parseAsyncApiFile(path)
        return readJsonFile(path).toPlain()
    }
}
