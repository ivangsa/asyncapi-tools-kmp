package com.asyncapi.kmp.tools.optimizer

import com.asyncapi.kmp.parser.AsyncApiParser
import kotlin.test.assertEquals
import kotlin.test.fail

internal suspend fun parseDocument(text: String): Map<String, Any?> {
    val root = AsyncApiParser.fromText(text).parse().getDocument().effectiveRoot
    @Suppress("UNCHECKED_CAST")
    return root as Map<String, Any?>
}

/** Deep equality of map-contract values, including map key order. */
internal fun assertValueEquals(expected: Any?, actual: Any?, path: String = "$") {
    when {
        expected is Map<*, *> && actual is Map<*, *> -> {
            val eKeys = expected.keys.map { it.toString() }
            val aKeys = actual.keys.map { it.toString() }
            if (eKeys != aKeys) {
                fail("$path key order/set: expected $eKeys but was $aKeys")
            }
            for (key in eKeys) {
                assertValueEquals(expected[key], actual[key], "$path.$key")
            }
        }
        expected is List<*> && actual is List<*> -> {
            assertEquals(expected.size, actual.size, "$path length")
            expected.indices.forEach { i -> assertValueEquals(expected[i], actual[i], "$path[$i]") }
        }
        expected is Number && actual is Number -> {
            assertEquals(expected.toDouble(), actual.toDouble(), path)
        }
        else -> assertEquals(expected, actual, path)
    }
}

internal fun defaultRules(
    moveAllToComponents: Boolean,
    moveDuplicatesToComponents: Boolean,
): OptimizerRules = OptimizerRules(
    reuseComponents = true,
    removeComponents = true,
    moveAllToComponents = moveAllToComponents,
    moveDuplicatesToComponents = moveDuplicatesToComponents,
)
