package com.asyncapi.kmp.modelina.render

import com.asyncapi.kmp.modelina.metamodel.ConstrainedAnyModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModelOptions
import com.asyncapi.kmp.modelina.metamodel.ConstrainedReferenceModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedStringModel
import kotlin.test.Test
import kotlin.test.assertEquals

// Port of test/helpers/DependencyHelpers.spec.ts.
class DependencyHelpersTest {
    // describe('renderJavaScriptDependency')
    @Test
    fun `should render accurate CJS dependency`() {
        val renderedDependency = renderJavaScriptDependency("test", "test2", "CJS")
        assertEquals("const test = require('test2');", renderedDependency)
    }

    @Test
    fun `should render accurate ESM dependency`() {
        val renderedDependency = renderJavaScriptDependency("test", "test2", "ESM")
        assertEquals("import test from 'test2';", renderedDependency)
    }

    // describe('makeUnique')
    @Test
    fun `should remove duplicate regular instances`() {
        val stringModel = ConstrainedStringModel("", null, ConstrainedMetaModelOptions(), "")
        val nonUniqueArray = listOf(stringModel, stringModel)
        val uniqueArray = makeUnique(nonUniqueArray)
        assertEquals(1, uniqueArray.size)
    }

    @Test
    fun `should remove duplicate reference instances`() {
        val stringModel = ConstrainedStringModel("", null, ConstrainedMetaModelOptions(), "")
        val ref1 = ConstrainedReferenceModel("", null, ConstrainedMetaModelOptions(), "", stringModel)
        val nonUniqueArray = listOf(ref1, ref1)
        val uniqueArray = makeUnique(nonUniqueArray)
        assertEquals(1, uniqueArray.size)
    }

    @Test
    fun `should remove duplicate reference instances if the same name but different instance`() {
        val stringModel = ConstrainedStringModel("", null, ConstrainedMetaModelOptions(), "")
        val ref1 = ConstrainedReferenceModel("name", null, ConstrainedMetaModelOptions(), "", stringModel)
        val ref2 = ConstrainedReferenceModel("name", null, ConstrainedMetaModelOptions(), "", stringModel)
        val nonUniqueArray = listOf(ref1, ref2)
        val uniqueArray = makeUnique(nonUniqueArray)
        assertEquals(1, uniqueArray.size)
    }

    @Test
    fun `should remove duplicate reference value instances`() {
        val stringModel = ConstrainedStringModel("", null, ConstrainedMetaModelOptions(), "")
        val ref1 = ConstrainedReferenceModel("", null, ConstrainedMetaModelOptions(), "", stringModel)
        val ref2 = ConstrainedReferenceModel("", null, ConstrainedMetaModelOptions(), "", stringModel)
        val nonUniqueArray = listOf(ref1, ref2)
        val uniqueArray = makeUnique(nonUniqueArray)
        assertEquals(1, uniqueArray.size)
    }

    @Test
    fun `should remove duplicate name and type models`() {
        val stringModel = ConstrainedStringModel("", null, ConstrainedMetaModelOptions(), "")
        val ref = ConstrainedReferenceModel("name", null, ConstrainedMetaModelOptions(), "type", stringModel)
        val any = ConstrainedAnyModel("name", null, ConstrainedMetaModelOptions(), "type")
        val nonUniqueArray = listOf(ref, any)
        val uniqueArray = makeUnique(nonUniqueArray)
        assertEquals(1, uniqueArray.size)
    }
}
