package com.asyncapi.kmp.modelina.testing

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GoldensTest {
    @Test
    fun readsSmokeGolden() {
        val g = Golden.load("smoke/typescript-address.json")
        assertTrue(g.modelina.startsWith("f8e205b"), g.modelina) // + testing/oracle/patches stamp
        assertEquals(listOf("Address", "ReservedStatus", "ReservedLocation"), g.models.map { it.modelName })
        assertTrue(g.models.first().result.startsWith("class Address {\n"))
        assertMatchesGolden(g, g.models)
    }
}
