package com.asyncapi.kmp.modelina.jscompat

import kotlin.test.Test
import kotlin.test.assertEquals

class JsObjectTest {
    @Test
    fun `entries in JS Object_entries order`() {
        val map = linkedMapOf("default" to 1, "201" to 2, "200" to 3, "2XX" to 4, "007" to 5, "4294967295" to 6, "4294967294" to 7, "0" to 8)
        assertEquals(
            listOf("0", "200", "201", "4294967294", "default", "2XX", "007", "4294967295"),
            jsObjectEntries(map).map { it.key },
        )
    }
}
