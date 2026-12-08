package com.asyncapi.kmp.tools.optimizer.util

import com.asyncapi.kmp.tools.optimizer.OptimizerErrorCode
import com.asyncapi.kmp.tools.optimizer.OptimizerInputError
import com.asyncapi.kmp.tools.optimizer.internal.OptimizableComponent
import com.asyncapi.kmp.tools.optimizer.internal.PathSeg
import com.asyncapi.kmp.tools.optimizer.internal.compareComponents
import com.asyncapi.kmp.tools.optimizer.internal.isEqual
import com.asyncapi.kmp.tools.optimizer.internal.isInChannels
import com.asyncapi.kmp.tools.optimizer.internal.isInComponents
import com.asyncapi.kmp.tools.optimizer.internal.toJS
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Upstream: packages/optimizer/test/utils/Helpers.spec.ts
 *
 * Dropped: none. `toJS` of a YAML string uses the KMP parser instead of the `yaml` package.
 */
class HelpersTest {
    private val testObject1 = mapOf(
        "streetlightId" to mapOf("schema" to mapOf("type" to "string", "x-extension" to "different_value")),
    )
    private val testObject1Copy = mapOf(
        "streetlightId" to mapOf("schema" to mapOf("type" to "string", "x-extension" to "value")),
    )
    private val testObject2 = mapOf("streetlightId" to mapOf("schema" to mapOf("type" to "number")))

    @Test
    fun `compareComponents should return true`() {
        assertTrue(compareComponents(testObject1, testObject1Copy))
    }

    @Test
    fun `compareComponents should return false`() {
        assertFalse(compareComponents(testObject1, testObject2))
    }

    @Test
    fun `compareComponents ignores extra x-* keys only on the first argument`() {
        val base = mapOf("type" to "string")
        val extraOnFirst = mapOf("type" to "string", "x-only" to 1)
        val extraOnSecond = mapOf("type" to "string", "x-only" to 1)
        assertTrue(compareComponents(extraOnFirst, base))
        assertFalse(compareComponents(base, extraOnSecond))
    }

    @Test
    fun `isEqual should return true`() {
        assertTrue(isEqual(testObject2, testObject2, true))
        assertTrue(isEqual(testObject1, testObject1Copy, true))
        assertTrue(isEqual(testObject1, testObject1Copy, false))
    }

    @Test
    fun `isEqual should return false`() {
        assertFalse(isEqual(testObject2, testObject2, false))
    }

    @Test
    fun `isInComponents should return true`() {
        assertTrue(isInComponents(comp("components", "messages", "message1")))
    }

    @Test
    fun `isInComponents should return false`() {
        assertFalse(isInComponents(comp("channels", "channel1", "message")))
    }

    @Test
    fun `toJS should convert all input types to Object`() = runTest {
        val jsonObject = mapOf(
            "components" to mapOf(
                "messages" to mapOf(
                    "unusedMessage" to mapOf(
                        "name" to "unusedMessage",
                        "title" to "Thismessageisnotusedinanychannel.",
                    ),
                ),
            ),
        )
        val fromMap = toJS(jsonObject) as Map<*, *>
        val fromJson = toJS("""{"components":{"messages":{"unusedMessage":{"name":"unusedMessage","title":"Thismessageisnotusedinanychannel."}}}}""") as Map<*, *>
        val fromYaml = toJS(
            """
            components:
              messages:
                unusedMessage:
                  name: unusedMessage
                  title: Thismessageisnotusedinanychannel.
            """.trimIndent(),
        ) as Map<*, *>
        assertEquals("unusedMessage", ((fromMap["components"] as Map<*, *>)["messages"] as Map<*, *>)["unusedMessage"].let { (it as Map<*, *>)["name"] })
        assertEquals("unusedMessage", ((fromJson["components"] as Map<*, *>)["messages"] as Map<*, *>)["unusedMessage"].let { (it as Map<*, *>)["name"] })
        assertEquals("unusedMessage", ((fromYaml["components"] as Map<*, *>)["messages"] as Map<*, *>)["unusedMessage"].let { (it as Map<*, *>)["name"] })
    }

    @Test
    fun `toJS should throw OptimizerInputError for unsupported input types`() = runTest {
        val err = assertFailsWith<OptimizerInputError> { toJS(42) }
        assertEquals(OptimizerErrorCode.INPUT_INVALID, err.code)
    }

    @Test
    fun `isInChannels should return true`() {
        assertTrue(isInChannels(comp("channels", "channel1", "message")))
    }

    @Test
    fun `isInChannels should return false`() {
        assertFalse(isInChannels(comp("components", "messages", "message1")))
    }
}

private fun comp(vararg keys: String) = OptimizableComponent(
    keys.map { PathSeg.Key(it) },
    emptyMap<String, Any?>(),
)
