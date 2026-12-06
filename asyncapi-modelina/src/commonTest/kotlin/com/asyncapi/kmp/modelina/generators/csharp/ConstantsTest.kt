package com.asyncapi.kmp.modelina.generators.csharp

import com.asyncapi.kmp.modelina.metamodel.ConstrainedAnyModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModelOptions
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectPropertyModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedReferenceModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedStringModel
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// No upstream spec for src/generators/csharp/Constants.ts.
class ConstantsTest {
    private fun property(model: ConstrainedMetaModel) = ConstrainedObjectPropertyModel("p", "p", true, model)
    private fun ofType(type: String) = property(ConstrainedAnyModel("m", null, ConstrainedMetaModelOptions(), type))

    @Test
    fun `should detect reserved keywords`() {
        assertTrue(isReservedCSharpKeyword("return"))
        assertTrue(isReservedCSharpKeyword("Return"))
        assertFalse(isReservedCSharpKeyword("Return", forceLowerCase = false))
        assertFalse(isReservedCSharpKeyword("notReserved"))
    }

    @Test
    fun `should classify property types`() {
        assertTrue(isPrimitive(ofType("double")))
        assertFalse(isPrimitive(ofType("double?")))
        assertTrue(isStringRenderingType(ofType("System.Guid")))
        assertFalse(isStringRenderingType(ofType("string")))
    }

    @Test
    fun `should detect referenced enums`() {
        val enum = ConstrainedEnumModel("E", null, ConstrainedMetaModelOptions(), "E", mutableListOf())
        assertTrue(isEnum(property(ConstrainedReferenceModel("r", null, ConstrainedMetaModelOptions(), "E", enum))))
        assertFalse(isEnum(property(enum)))
        assertFalse(isEnum(property(ConstrainedStringModel("s", null, ConstrainedMetaModelOptions(), "string"))))
    }
}
