package com.asyncapi.kmp.modelina.jscompat

import com.asyncapi.kmp.modelina.testing.TestPaths
import com.asyncapi.kmp.modelina.testing.readJsonFile
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals

/** Expected `String(n)` / `JSON.stringify(n)` generated in Node from IEEE-754 bit patterns. */
class JsNumberTest {
    private val cases = readJsonFile("${TestPaths.MODULE_DIR}/src/commonTest/resources/jscompat/numbers.json").jsonArray
        .map { it.jsonObject }
        .map { Triple(Double.fromBits(it["bits"]!!.jsonPrimitive.content.toULong(16).toLong()), it["string"]!!.jsonPrimitive.content, it["json"]!!.jsonPrimitive.content) }

    @Test
    fun numberToStringMatchesJs() {
        val failures = cases.filter { (d, s, _) -> jsDoubleToString(d) != s }
            .map { (d, s, _) -> "bits=${d.toRawBits().toULong().toString(16)} expected $s got ${jsDoubleToString(d)}" }
        assertEquals(emptyList(), failures.take(20), "${failures.size} failures of ${cases.size}")
    }

    @Test
    fun jsonStringifyNumberMatchesJs() {
        val failures = cases.filter { (d, _, j) -> jsonStringify(d) != j }.map { (d, _, j) -> "$d expected $j got ${jsonStringify(d)}" }
        assertEquals(emptyList(), failures.take(20), "${failures.size} failures")
    }

    @Test
    fun longGoesThroughDouble() {
        assertEquals("9007199254740992", jsNumberToString(9007199254740993L)) // 2^53+1 is not representable in JS
        assertEquals("1e+21", jsNumberToString(1_000_000_000_000_000_000_000.0))
        assertEquals("42", jsNumberToString(42))
    }
}
