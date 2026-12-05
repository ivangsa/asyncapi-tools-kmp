package com.asyncapi.kmp.modelina.interpreter

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

// R.005: SchemaDialect replaces upstream `instanceof Draft4Schema/Draft6Schema/AsyncapiV2Schema/...` checks;
// the schema view reads wrong JSON types as absent. Upstream dialect specs proper are ported with M3.001-M3.003.
class SchemaDialectTest {
    @Test
    fun `draft 4 ignores const`() {
        val model = assertNotNull(interpretSchema(obj("const" to "a"), dialect = SchemaDialect.DRAFT4))
        assertEquals(false, model.hasConst)
        assertNull(model.typeValue)
    }

    @Test
    fun `draft 6 ignores then and else`() {
        val schema = obj("then" to obj("type" to "string"), "else" to obj("type" to "number"))
        assertNull(interpretSchema(schema, dialect = SchemaDialect.DRAFT6)?.typeValue)
        assertEquals(listOf("string", "number"), interpretSchema(schema, dialect = SchemaDialect.DRAFT7)?.typeValue)
    }

    @Test
    fun `discriminator keyword shape depends on dialect`() {
        val stringForm = obj("discriminator" to "kind")
        val objectForm = obj("discriminator" to obj("propertyName" to "kind"))
        assertNull(Interpreter(SchemaDialect.DRAFT7).discriminatorProperty(stringForm))
        assertEquals("kind", Interpreter(SchemaDialect.ASYNCAPI).discriminatorProperty(stringForm))
        assertEquals("kind", Interpreter(SchemaDialect.SWAGGER2).discriminatorProperty(stringForm))
        assertNull(Interpreter(SchemaDialect.ASYNCAPI).discriminatorProperty(objectForm))
        assertEquals("kind", Interpreter(SchemaDialect.OPENAPI3).discriminatorProperty(objectForm))
    }

    @Test
    fun `discriminator property const becomes enum`() {
        val schema = obj(
            "discriminator" to "kind",
            "oneOf" to arr(obj("properties" to obj("kind" to obj("const" to "cat")))),
        )
        val model = assertNotNull(interpretSchema(schema, dialect = SchemaDialect.ASYNCAPI))
        assertEquals("kind", model.discriminatorName)
        val kind = assertNotNull(model.unionModels?.single()?.property("kind"))
        assertEquals(listOf<Any?>("cat"), kind.enumValues)
        assertEquals("cat", kind.constValue)
        // JSON Schema: no discriminator, const only
        val plain = assertNotNull(interpretSchema(schema))
        assertNull(plain.unionModels?.single()?.property("kind")?.enumValues)
    }

    @Test
    fun `keywords with the wrong JSON type are ignored`() {
        // QUIRK Q4 (obsolete): upstream `properties: null` throws TypeError
        val model = assertNotNull(
            interpretSchema(obj("type" to "object", "properties" to null, "patternProperties" to "x", "allOf" to 1L)),
        )
        assertEquals("object", model.typeValue)
        assertNull(model.propertyNames)
        assertNull(model.patternNames)
    }
}
