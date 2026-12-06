package com.asyncapi.kmp.modelina.interpreter

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertSame

/**
 * Port of test/interpreter/unit/Interpreter.spec.ts and test/interpreter/Intepreter.spec.ts as behavior specs (D20):
 * schema in, model out, real Interpreter. "should always try to interpret X" = keyword X has its effect.
 *
 * Some of these test are purely theoretical and have little if any merit
 * on a JSON Schema which actually makes sense but are used to test the principles.
 */
class InterpreterTest {
    @Test
    fun `should return empty model if false schema`() {
        assertNull(interpretSchema(false))
    }

    @Test
    fun `should inherit types from schema`() {
        val model = assertNotNull(interpretSchema(obj("type" to arr("string", "number"))))
        assertEquals(listOf("string", "number"), model.typeValue)
    }

    @Test
    fun `should inherit type from schema`() {
        val model = assertNotNull(interpretSchema(obj("type" to "string", "format" to "date-time")))
        assertEquals("string", model.typeValue)
        assertEquals("date-time", model.formatValue)
    }

    @Test
    fun `should ignore empty format`() {
        val model = assertNotNull(interpretSchema(obj("type" to "string", "format" to "")))
        assertNull(model.formatValue)
    }

    @Test
    fun `should return model with all types if true schema`() {
        val model = assertNotNull(interpretSchema(true))
        assertEquals(ALL_TYPES, model.typeValue)
        assertEquals(true, model.input)
        assertNull(model.id)
    }

    @Test
    fun `should set id of model if enum`() {
        val model = assertNotNull(interpretSchema(obj("enum" to arr("value"))))
        assertEquals("anonymSchema1", model.id)
    }

    @Test
    fun `should set id of model if object`() {
        val model = assertNotNull(interpretSchema(obj("type" to "object")))
        assertEquals("anonymSchema1", model.id)
    }

    @Test
    fun `should set custom id of model if object`() {
        val model = assertNotNull(interpretSchema(obj("\$id" to "test")))
        assertEquals("test", model.id)
    }

    @Test
    fun `should prefer title over id and inferred name`() {
        val model = assertNotNull(
            interpretSchema(obj("title" to "t", "\$id" to "i", "x-modelgen-inferred-name" to "n")),
        )
        assertEquals("t", model.id)
        assertEquals("n", interpretSchema(obj("x-modelgen-inferred-name" to "n"))?.id)
    }

    @Test
    fun `should number anonymous schemas in completion order`() {
        val model = assertNotNull(
            interpretSchema(obj("properties" to obj("a" to obj("type" to "string"), "b" to obj("type" to "string")))),
        )
        assertEquals("anonymSchema1", model.property("a")?.id)
        assertEquals("anonymSchema2", model.property("b")?.id)
        assertEquals("anonymSchema3", model.id)
    }

    @Test
    fun `should set required list of properties`() {
        val model = assertNotNull(interpretSchema(obj("required" to arr("test"))))
        assertEquals(listOf("test"), model.requiredNames)
    }

    @Test
    fun `should support recursive schemas`() {
        val schema1 = obj()
        val schema2 = obj("anyOf" to arr(schema1))
        schema1["anyOf"] = arr(schema2)
        val model = assertNotNull(interpretSchema(schema1))
        assertSame(schema1, model.input)
        assertEquals("anonymSchema2", model.id)
        val inner = assertNotNull(model.unionModels?.single())
        assertEquals("anonymSchema1", inner.id)
        assertSame(model, inner.unionModels?.single())
    }

    // describe('combineSchemas')
    @Test
    fun `combineSchemas should combine single schema with model`() {
        val schema = obj("required" to arr("test"))
        val model = emptyModel()
        combineSchema(schema, model, schema)
        assertEquals(listOf("test"), model.requiredNames)
        assertEquals("anonymSchema1", model.id)
        assertSame(schema, model.input)
    }

    @Test
    fun `combineSchemas should ignore non-object schemas`() {
        val model = emptyModel()
        combineSchema(true, model, true)
        assertNull(model.typeValue)
        assertNull(model.input)
    }

    @Test
    fun `should always try to interpret properties`() {
        val model = assertNotNull(interpretSchema(obj("properties" to obj("a" to obj("type" to "string")))))
        assertEquals("string", model.property("a")?.typeValue)
    }

    @Test
    fun `should always try to interpret const`() {
        val model = assertNotNull(interpretSchema(obj("const" to "x")))
        assertEquals("x", model.constValue)
    }

    @Test
    fun `should always try to interpret enum`() {
        val model = assertNotNull(interpretSchema(obj("enum" to arr("a", "b"))))
        assertEquals(listOf("a", "b"), model.enumValues)
    }

    @Test
    fun `should always try to interpret allOf`() {
        val model = assertNotNull(interpretSchema(obj("allOf" to arr(obj("properties" to obj("a" to obj("type" to "string")))))))
        assertEquals("string", model.property("a")?.typeValue)
    }

    @Test
    fun `should always try to interpret items`() {
        val model = assertNotNull(interpretSchema(obj("items" to obj("type" to "string"))))
        assertEquals("string", model.itemModel?.typeValue)
    }

    @Test
    fun `should always try to interpret additionalProperties`() {
        val model = assertNotNull(interpretSchema(obj("type" to "object", "additionalProperties" to obj("type" to "string"))))
        assertEquals("string", model.additionalPropertiesModel?.typeValue)
    }

    @Test
    fun `should always try to interpret not`() {
        val model = assertNotNull(interpretSchema(obj("type" to arr("string", "number"), "not" to obj("type" to "string"))))
        assertEquals("number", model.typeValue)
    }

    @Test
    fun `should always try to interpret dependencies`() {
        val model = assertNotNull(
            interpretSchema(obj("dependencies" to obj("a" to obj("properties" to obj("b" to obj("type" to "string")))))),
        )
        assertEquals("string", model.property("b")?.typeValue)
    }

    @Test
    fun `should always try to interpret if then else`() {
        val model = assertNotNull(interpretSchema(obj("then" to obj("properties" to obj("a" to obj("type" to "string"))))))
        assertEquals("string", model.property("a")?.typeValue)
    }

    @Test
    fun `should always try to interpret additionalItems`() {
        val model = assertNotNull(interpretSchema(obj("type" to "array", "additionalItems" to obj("type" to "string"))))
        assertEquals("string", model.additionalItemsModel?.typeValue)
    }

    @Test
    fun `should support primitive roots`() {
        val schema = obj("type" to "string")
        val model = assertNotNull(interpretSchema(schema))
        assertSame(schema, model.input)
        assertEquals("anonymSchema1", model.id)
        assertEquals("string", model.typeValue)
        assertNull(model.additionalItemsModel)
        assertNull(model.additionalPropertiesModel)
        assertNull(model.propertyNames)
        assertNull(model.itemModel)
        assertNull(model.enumValues)
    }

    // describe('discriminatorProperty'): AsyncAPI here (M3.001); SwaggerV2Schema/OpenapiV3Schema with M3.002-M3.003.
    @Test
    fun `should interpret AsyncapiV2Schema discriminator property`() {
        val schema = obj("discriminator" to "AsyncapiV2SchemaDiscriminatorPropertyName")
        assertEquals("AsyncapiV2SchemaDiscriminatorPropertyName", Interpreter(SchemaDialect.ASYNCAPI).discriminatorProperty(schema))
    }

    @Test
    fun `should use cache for the same schema`() {
        val schema = obj("type" to "object")
        val interpreter = Interpreter()
        assertSame(interpretSchema(schema, interpreter = interpreter), interpretSchema(schema, interpreter = interpreter))
    }

    @Test
    fun `should not use cache if disableCache is set`() {
        val schema = obj("type" to "object")
        val interpreter = Interpreter()
        val model1 = assertNotNull(interpretSchema(schema, interpreter = interpreter))
        val model2 = assertNotNull(interpretSchema(schema, disableCache = true, interpreter = interpreter))
        assertNotSame(model1, model2)
    }

    // describe('discriminatorProperty'): SwaggerV2Schema / OpenapiV3Schema (M3.002, M3.003) = the dialect of the run.
    @Test
    fun `should interpret SwaggerV2Schema discriminator property`() {
        val schema = obj("discriminator" to "SwaggerV2SchemaDiscriminatorPropertyName", "type" to "object", "\$id" to "test")
        assertEquals("SwaggerV2SchemaDiscriminatorPropertyName", Interpreter(SchemaDialect.SWAGGER2).discriminatorProperty(schema))
    }

    @Test
    fun `should interpret OpenapiV3Schema discriminator property`() {
        val schema = obj(
            "discriminator" to obj("propertyName" to "OpenapiV3SchemaDiscriminatorPropertyName"),
            "type" to "object",
            "\$id" to "test",
        )
        assertEquals("OpenapiV3SchemaDiscriminatorPropertyName", Interpreter(SchemaDialect.OPENAPI3).discriminatorProperty(schema))
    }

    // describe('nullable') (OpenapiV3Schema, M3.002)
    @Test
    fun `should add null type for OpenAPI 3_0 schema with nullable true`() {
        val model = interpretSchema(obj("type" to "string", "nullable" to true), dialect = SchemaDialect.OPENAPI3)
        assertEquals(listOf("string", "null"), model?.typeValue)
    }

    @Test
    fun `should not add null type when nullable is false`() {
        val model = interpretSchema(obj("type" to "string", "nullable" to false), dialect = SchemaDialect.OPENAPI3)
        assertEquals("string", model?.typeValue)
    }

    @Test
    fun `should not add null type when nullable is not present`() {
        assertEquals("string", interpretSchema(obj("type" to "string"), dialect = SchemaDialect.OPENAPI3)?.typeValue)
    }

    @Test
    fun `should not duplicate null type if already present`() {
        val model = interpretSchema(obj("type" to arr("string", "null"), "nullable" to true), dialect = SchemaDialect.OPENAPI3)
        assertEquals(listOf("string", "null"), model?.typeValue)
    }

    @Test
    fun `should handle nullable on object type`() {
        val model = interpretSchema(obj("type" to "object", "nullable" to true), dialect = SchemaDialect.OPENAPI3)
        assertEquals(listOf("object", "null"), model?.typeValue)
    }

    @Test
    fun `should handle nullable on integer type`() {
        val model = interpretSchema(obj("type" to "integer", "nullable" to true), dialect = SchemaDialect.OPENAPI3)
        assertEquals(listOf("integer", "null"), model?.typeValue)
    }

    // test/interpreter/Intepreter.spec.ts (snapshot of the CommonModel, D20: explicit asserts instead)
    @Test
    fun `should return multiple separate models`() {
        val testProp = obj("\$id" to "schema2", "type" to "object")
        val schema = obj("\$id" to "schema1", "properties" to obj("testProp" to testProp))
        val model = assertNotNull(interpretSchema(schema))

        assertEquals("schema1", model.id)
        assertEquals("object", model.typeValue)
        assertSame(schema, model.input)
        // additionalItems: interpreted before `properties` made the model an object
        assertEquals(ALL_TYPES, model.additionalItemsModel?.typeValue)
        assertEquals(true, model.additionalItemsModel?.input)
        assertNull(model.additionalPropertiesModel)
        assertEquals(listOf("testProp"), model.propertyNames)

        val prop = assertNotNull(model.property("testProp"))
        assertNotSame(model, prop)
        assertEquals("schema2", prop.id)
        assertEquals("object", prop.typeValue)
        assertSame(testProp, prop.input)
        assertEquals(ALL_TYPES, prop.additionalPropertiesModel?.typeValue)
        assertNull(prop.additionalItemsModel)
        assertNull(prop.propertyNames)
    }
}
