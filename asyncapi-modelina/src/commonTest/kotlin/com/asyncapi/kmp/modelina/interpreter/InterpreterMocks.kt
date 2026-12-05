package com.asyncapi.kmp.modelina.interpreter

import com.asyncapi.kmp.modelina.metamodel.CommonModel
import com.asyncapi.kmp.modelina.metamodel.JsView
import com.asyncapi.kmp.modelina.metamodel.MergingOptions
import com.asyncapi.kmp.modelina.testing.MockFn

/** JS object literal (map contract). */
internal fun obj(vararg pairs: Pair<String, Any?>): MutableMap<String, Any?> = linkedMapOf(*pairs)

/** JS array literal. */
internal fun arr(vararg items: Any?): MutableList<Any?> = mutableListOf(*items)

/**
 * `jest.mock('.../Interpreter')` replacement: automocked methods record their args and return
 * `undefined` unless a return value is set (`mockReturnValue`).
 */
internal class MockInterpreter : Interpreter() {
    val interpretMock = MockFn()
    var interpretReturn: CommonModel? = null
    val interpretAndCombineSchemaMock = MockFn()
    val discriminatorPropertyMock = MockFn()
    var discriminatorPropertyReturn: String? = null

    override fun interpret(schema: Any?, options: InterpreterOptions): CommonModel? {
        interpretMock.jsRecord(schema, options)
        return interpretReturn
    }

    override fun interpretAndCombineSchema(
        schema: Any?,
        currentModel: CommonModel,
        rootSchema: Any?,
        interpreterOptions: InterpreterOptions,
        mergingOptions: MergingOptions,
    ) {
        interpretAndCombineSchemaMock.jsRecord(schema, currentModel, rootSchema, interpreterOptions)
    }

    override fun discriminatorProperty(schema: Any?): String? {
        discriminatorPropertyMock.jsRecord(schema)
        return discriminatorPropertyReturn
    }
}

/** JS view of a mock argument (jest records references; equality is structural). */
private fun toJs(value: Any?, view: JsView): Any? = when (value) {
    is InterpreterOptions -> linkedMapOf<String, Any?>(
        "allowInheritance" to value.allowInheritance,
        "ignoreAdditionalProperties" to value.ignoreAdditionalProperties,
        "ignoreAdditionalItems" to value.ignoreAdditionalItems,
        "discriminator" to value.discriminator,
        "disableCache" to value.disableCache,
    ).filterValues { it != null }
    is MergingOptions -> linkedMapOf<String, Any?>("constrictModels" to value.constrictModels).filterValues { it != null }
    else -> view.wrap(value)
}

internal fun MockFn.jsRecord(vararg args: Any?) {
    val view = JsView()
    record(*args.map { toJs(it, view) }.toTypedArray())
}

/** `toHaveBeenNthCalledWith` over [jsRecord]ed calls. */
internal fun MockFn.assertJsNthCalledWith(n: Int, vararg args: Any?) {
    val view = JsView()
    assertNthCalledWith(n, *args.map { toJs(it, view) }.toTypedArray())
}
