package com.asyncapi.kmp.modelina.testing

import com.asyncapi.kmp.modelina.constrain.Constraints
import com.asyncapi.kmp.modelina.constrain.TypeContext
import com.asyncapi.kmp.modelina.constrain.TypeMapping
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.render.AbstractDependencyManager

// Port of test/TestUtils/TestConstrainer.ts.
// jest.fn() mocks -> lambdas recording into [MockFn]s (`mocked*Calls`); jest.clearAllMocks() -> [clearConstrainerMocks].
// Module-level like upstream (jest isolates modules per spec file; here they are process-wide: clear before use).

/** Call recorders of [mockedTypeMapping], keyed like the TypeMapping properties. */
internal object MockedTypeMappingCalls {
    val Object = MockFn()
    val Reference = MockFn()
    val Any = MockFn()
    val Float = MockFn()
    val Integer = MockFn()
    val String = MockFn()
    val Boolean = MockFn()
    val Tuple = MockFn()
    val Array = MockFn()
    val Enum = MockFn()
    val Union = MockFn()
    val Dictionary = MockFn()
    val all get() = listOf(Object, Reference, Any, Float, Integer, String, Boolean, Tuple, Array, Enum, Union, Dictionary)
}

/** Call recorders of [mockedConstraints]. */
internal object MockedConstraintsCalls {
    val enumKey = MockFn()
    val enumValue = MockFn()
    val modelName = MockFn()
    val propertyKey = MockFn()
    val constant = MockFn()
    val all get() = listOf(enumKey, enumValue, modelName, propertyKey, constant)
}

private fun <T : ConstrainedMetaModel> mockReturnValue(
    fn: MockFn,
    value: String,
): (TypeContext<T, Any?, AbstractDependencyManager?>) -> String = { context ->
    fn.record(context)
    value
}

internal val mockedTypeMapping: TypeMapping<Any?, AbstractDependencyManager?> = with(MockedTypeMappingCalls) {
    TypeMapping(
        Object = mockReturnValue(Object, "object"),
        Reference = mockReturnValue(Reference, "reference"),
        Any = mockReturnValue(Any, "any"),
        Float = mockReturnValue(Float, "float"),
        Integer = mockReturnValue(Integer, "integer"),
        String = mockReturnValue(String, "string"),
        Boolean = mockReturnValue(Boolean, "boolean"),
        Tuple = mockReturnValue(Tuple, "tuple"),
        Array = mockReturnValue(Array, "array"),
        Enum = mockReturnValue(Enum, "enum"),
        Union = mockReturnValue(Union, "union"),
        Dictionary = mockReturnValue(Dictionary, "dictionary"),
    )
}

internal val mockedConstraints: Constraints<Any?> = with(MockedConstraintsCalls) {
    Constraints(
        enumKey = { context -> enumKey.record(context); context.enumKey },
        enumValue = { context -> enumValue.record(context); context.enumValue },
        modelName = { context -> modelName.record(context); context.modelName },
        propertyKey = { context -> propertyKey.record(context); context.objectPropertyModel.propertyName },
        // upstream destructures `{ constValue }`, which ConstantContext does not have: always undefined
        constant = { context -> constant.record(context); null },
    )
}

/** `jest.clearAllMocks()` for the constrainer mocks. */
internal fun clearConstrainerMocks() {
    MockedTypeMappingCalls.all.forEach { it.mockClear() }
    MockedConstraintsCalls.all.forEach { it.mockClear() }
}
