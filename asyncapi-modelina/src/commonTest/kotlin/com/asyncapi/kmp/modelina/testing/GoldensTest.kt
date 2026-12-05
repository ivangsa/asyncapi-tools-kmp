package com.asyncapi.kmp.modelina.testing

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GoldensTest {
    @Test
    fun readsSmokeGolden() {
        val g = Golden.load("smoke/typescript-address.json")
        assertEquals("f8e205b+Q2+Q3+Q6+Q7+Q8", g.modelina)
        assertEquals(listOf("Address", "ReservedStatus", "ReservedLocation"), g.models.map { it.modelName })
        assertTrue(g.models.first().result.startsWith("class Address {\n"))
        assertMatchesGolden(g, g.models)
    }
}
