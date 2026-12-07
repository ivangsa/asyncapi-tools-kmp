package com.asyncapi.kmp.modelina.generators.cplusplus

import com.asyncapi.kmp.modelina.constrain.ConstantContext
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModelOptions
import com.asyncapi.kmp.modelina.metamodel.ConstrainedStringModel
import kotlin.test.Test
import kotlin.test.assertNull

// Port of test/generators/cplusplus/constrainer/ConstantConstrainer.spec.ts.
class ConstantConstrainerTest {
    @Test
    fun `should return undefined`() {
        val model = ConstrainedStringModel("test", null, ConstrainedMetaModelOptions(), "")
        assertNull(cplusplusConstantConstraint()(ConstantContext(model, CplusplusOptions())))
    }
}
