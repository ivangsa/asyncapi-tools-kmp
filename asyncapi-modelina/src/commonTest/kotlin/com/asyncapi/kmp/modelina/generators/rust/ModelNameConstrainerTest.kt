package com.asyncapi.kmp.modelina.generators.rust

import com.asyncapi.kmp.modelina.constrain.ModelNameContext
import kotlin.test.Test
import kotlin.test.assertEquals

// Port of test/generators/rust/constrainer/ModelNameConstrainer.spec.ts.
class ModelNameConstrainerTest {
    private fun name(modelName: String) = RustDefaultConstraints.modelName(ModelNameContext(modelName, RustOptions()))

    @Test
    fun `should never render special chars`() = assertEquals("Percent", name("%"))

    @Test
    fun `should never render number as start char`() = assertEquals("Number1", name("1"))

    @Test
    fun `should never contain empty name`() = assertEquals("Empty", name(""))

    @Test
    fun `should use constant naming format`() =
        assertEquals("SomeWeirdValueExclamationQuotationHash2", name("some weird_value!\"#2"))

    @Test
    fun `Reserved keywords should not take effect when naming formatter changes its format`() =
        assertEquals("Return", name("return"))

    @Test
    fun `custom constraints should make sure reserved keywords cannot be rendered`() {
        val constrain = rustModelNameConstraint(RustModelNameConstraints(namingFormatter = { it }))
        assertEquals("reserved_return", constrain(ModelNameContext("return", RustOptions())))
    }
}
