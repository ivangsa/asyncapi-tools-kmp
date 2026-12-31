package com.asyncapi.kmp.modelina.generators.blood

import com.asyncapi.kmp.modelina.constrain.ModelNameContext
import kotlin.test.Test
import kotlin.test.assertEquals

class BloodConstrainersTest {
    private fun modelName(name: String) = BloodDefaultConstraints.modelName(ModelNameContext(name, BloodOptions()))

    /** The fields of a struct whose properties are [keys]. */
    private fun fields(vararg keys: String): List<String> {
        val schema = mapOf("\$id" to "Root", "type" to "object", "properties" to keys.associateWith { mapOf("type" to "integer") })
        return Regex("pub (\\S+): Option").findAll(BloodGenerator().generate(schema).single().result).map { it.groupValues[1] }.toList()
    }

    private fun variants(vararg values: Any?): List<String> {
        val schema = mapOf("\$id" to "Root", "type" to "object", "properties" to mapOf("a" to mapOf("title" to "Value", "enum" to values.toList())))
        val code = BloodGenerator().generate(schema).first { it.modelName == "Value" }.result
        val body = Regex("pub enum Value \\{([^}]*)\\}").find(code)!!.groupValues[1]
        return body.split(',').map { it.trim().substringAfterLast(' ') }.filter { it.isNotEmpty() }
    }

    @Test
    fun `model names are UpperCamel`() {
        assertEquals("OrderCreated", modelName("order_created"))
        assertEquals("UserCreatedV2", modelName("user.created-v2"))
        assertEquals("ComExampleUser", modelName("com.example/User"))
        assertEquals("Number1st", modelName("1st"))
        assertEquals("Number1st", modelName("_1st"))
        assertEquals("Empty", modelName(""))
        assertEquals("Empty", modelName("日本"))
        assertEquals("DollarRef", modelName("\$ref"))
    }

    @Test
    fun `a model cannot hide a prelude type`() {
        for (name in listOf("Option", "Vec", "Map", "Self", "Show", "Eq", "Copy")) assertEquals("Reserved$name", modelName(name))
        assertEquals("Type", modelName("type"))
    }

    @Test
    fun `fields are snake_case and unique`() {
        assertEquals(listOf("foo_bar", "reserved_foo_bar"), fields("fooBar", "foo_bar").sorted())
        assertEquals(listOf("user_id", "number_1st", "empty"), fields("user-id", "1st", "日本"))
    }

    @Test
    fun `a reserved word keeps its name`() {
        assertEquals(listOf("r#match", "r#self", "r#loop", "type", "in"), fields("match", "self", "loop", "type", "in"))
        for (word in RESERVED_BLOOD_KEYWORDS - setOf("Self", "_")) assertEquals(listOf("r#$word"), fields(word))
    }

    @Test
    fun `variants are unique after formatting`() {
        assertEquals(listOf("InProgress", "ReservedInProgress", "ReservedReservedInProgress"), variants("in-progress", "in_progress", "InProgress"))
        assertEquals(listOf("Minus1", "Number1", "Number1Dot5"), variants(-1, 1, 1.5))
        assertEquals(listOf("ReservedSelf", "Empty"), variants("self", ""))
    }

    @Test
    fun `file names`() {
        assertEquals("order_created.blood", BloodGenerator.fileName("OrderCreated"))
        for ((model, file) in mapOf("Package" to "package", "Workspace" to "workspace", "LoadTests" to "load_tests", "Tests" to "tests", "Con" to "con", "Com1" to "com1")) {
            assertEquals("${file}_model.blood", BloodGenerator.fileName(model))
        }
    }
}
