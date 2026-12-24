package com.asyncapi.kmp.modelina.testing

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.assertEquals

/** One generated model as recorded by the oracle (`testing/oracle/run.mjs`). */
internal data class GoldenModel(val modelName: String, val result: String, val dependencies: List<String>)

internal class Golden(val case: String, val modelina: String, val models: List<GoldenModel>, val caseJson: JsonObject) {
    companion object {
        /** @param case path under `testing/oracle/goldens`, e.g. `smoke/typescript-address.json` */
        fun load(case: String): Golden {
            val g = readJsonFile("${TestPaths.ORACLE_DIR}/goldens/$case").jsonObject
            val models = g["models"]!!.jsonArray.map { m ->
                val o = m.jsonObject
                GoldenModel(
                    modelName = o["modelName"]!!.jsonPrimitive.content,
                    result = o["result"]!!.jsonPrimitive.content,
                    dependencies = o["dependencies"]!!.jsonArray.map { it.jsonPrimitive.content },
                )
            }
            val caseJson = readJsonFile("${TestPaths.ORACLE_DIR}/cases/$case").jsonObject
            return Golden(g["case"]!!.jsonPrimitive.content, g["modelina"]!!.jsonPrimitive.content, models, caseJson)
        }
    }
}

/**
 * Exact comparison (D10): model order, names, dependencies and text; only line endings normalized.
 * Compares model by model first so a failure shows the first differing model, not a wall of text.
 */
internal fun assertMatchesGolden(golden: Golden, actual: List<GoldenModel>) {
    val norm = { s: String -> s.replace("\r\n", "\n").replace('\r', '\n') }
    assertEquals(golden.models.map { it.modelName }, actual.map { it.modelName }, "${golden.case}: model names/order")
    golden.models.zip(actual).forEach { (e, a) ->
        assertEquals(e.dependencies, a.dependencies, "${golden.case} :: ${e.modelName}: dependencies")
        assertEquals(norm(e.result), norm(a.result), "${golden.case} :: ${e.modelName}: result")
    }
}
