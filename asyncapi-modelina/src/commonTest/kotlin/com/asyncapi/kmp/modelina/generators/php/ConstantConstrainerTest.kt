package com.asyncapi.kmp.modelina.generators.php

import com.asyncapi.kmp.modelina.constrain.ConstantContext
import com.asyncapi.kmp.modelina.metamodel.ConstrainedConst
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModelOptions
import com.asyncapi.kmp.modelina.metamodel.ConstrainedStringModel
import kotlin.test.Test
import kotlin.test.assertNull

// Port of test/generators/php/constrainer/ConstantConstrainer.spec.ts.
// Dropped: `should return a ConstantConstraint type` (JS `typeof` check; the Kotlin type system guarantees it).
class ConstantConstrainerTest {
    @Test
    fun `should return a function that returns undefined`() {
        val model = ConstrainedStringModel("test", null, ConstrainedMetaModelOptions(const = ConstrainedConst("value")), "string")
        assertNull(phpConstantConstraint()(ConstantContext(model, PhpOptions())))
    }
}
