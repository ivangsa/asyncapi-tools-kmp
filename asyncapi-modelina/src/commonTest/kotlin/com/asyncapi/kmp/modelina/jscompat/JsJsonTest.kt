package com.asyncapi.kmp.modelina.jscompat

import com.asyncapi.kmp.modelina.testing.TestPaths
import com.asyncapi.kmp.modelina.testing.readJsonFile
import com.asyncapi.kmp.modelina.testing.toPlain
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class JsJsonTest {
    private val fixture = readJsonFile("${TestPaths.MODULE_DIR}/src/commonTest/resources/jscompat/json-stringify.json").jsonObject

    @Test
    fun stringsAreEscapedLikeJs() {
        for (c in fixture["strings"]!!.jsonArray.map { it.jsonObject }) {
            val input = c["input"]!!.jsonPrimitive.content
            assertEquals(c["json"]!!.jsonPrimitive.content, jsonStringify(input), "input code units ${input.map { it.code }}")
        }
    }

    @Test
    fun structuresMatchJs() {
        for (c in fixture["structures"]!!.jsonArray.map { it.jsonObject }) {
            assertEquals(c["json"]!!.jsonPrimitive.content, jsonStringify(c["input"]!!.toPlain()))
        }
    }

    @Test
    fun circularStructureThrowsLikeJs() {
        val a = LinkedHashMap<String, Any?>()
        a["self"] = listOf(a)
        assertFailsWith<JsCircularStructureException> { jsonStringify(a) }
    }

    @Test
    fun sharedNonCircularNodeIsFine() {
        val shared = mapOf("x" to 1L)
        assertEquals("""{"a":{"x":1},"b":{"x":1}}""", jsonStringify(mapOf("a" to shared, "b" to shared)))
    }

    @Test
    fun jsonValueEqualsComparesNumbersByValueAndContainersByIdentity() {
        assertTrue(jsonValueEquals(1L, 1.0))
        assertTrue(jsonValueEquals(Double.NaN, Double.NaN))
        assertTrue(jsonValueEquals("a", "a"))
        assertTrue(jsonValueEquals(null, null))
        assertFalse(jsonValueEquals("1", 1L))
        assertFalse(jsonValueEquals(true, 1L))
        assertFalse(jsonValueEquals(mapOf("a" to 1L), mapOf("a" to 1L)))
        val shared = listOf(1L)
        assertTrue(jsonValueEquals(shared, shared))
    }
}
