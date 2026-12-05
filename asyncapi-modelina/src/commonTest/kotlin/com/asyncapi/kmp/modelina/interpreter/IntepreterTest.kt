package com.asyncapi.kmp.modelina.interpreter

import com.asyncapi.kmp.modelina.metamodel.JsView
import com.asyncapi.kmp.modelina.testing.SnapFile
import com.asyncapi.kmp.modelina.testing.assertMatchesSnapshot
import com.asyncapi.kmp.modelina.testing.removeEmptyPropertiesFromObjects
import kotlin.test.Test

// Port of test/interpreter/Intepreter.spec.ts (upstream file name typo kept).
class IntepreterTest {
    private val snap = SnapFile.upstream("interpreter/__snapshots__/Intepreter.spec.ts.snap")

    @Test
    fun `should return multiple separate models`() {
        val schema = obj(
            "\$id" to "schema1",
            "properties" to obj("testProp" to obj("\$id" to "schema2", "type" to "object")),
        )
        val interpreter = Interpreter()
        val interpretedModel = interpreter.interpret(schema)
        assertMatchesSnapshot(
            snap,
            "Interpreter should return multiple separate models 1",
            JsView().wrap(removeEmptyPropertiesFromObjects(interpretedModel)),
        )
    }
}
