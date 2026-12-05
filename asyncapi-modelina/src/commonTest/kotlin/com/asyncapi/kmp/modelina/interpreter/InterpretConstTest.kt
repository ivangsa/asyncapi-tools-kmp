package com.asyncapi.kmp.modelina.interpreter

import com.asyncapi.kmp.modelina.metamodel.CommonModel
import kotlin.test.Test
import kotlin.test.assertNull

class InterpretConstTest {
    @Test
    fun `should not do anything if schema does not contain const`() {
        val model = CommonModel()
        val schema = obj("type" to "string")
        interpretConst(schema, model)
        // setType not.toHaveBeenCalled
        assertNull(model.type)
        assertNull(model.enum)
    }

    // `should not infer type from const if schema have type`, `should infer type and enum`,
    // `should not infer unknown type` (AsyncapiV2Schema): ported with M3.001.
}
