package com.asyncapi.kmp.modelina.metamodel

import com.asyncapi.kmp.modelina.testing.JsPrettyObject
import com.asyncapi.kmp.modelina.testing.assertJestEquals
import com.asyncapi.kmp.modelina.testing.assertJestMatchObject
import com.asyncapi.kmp.modelina.util.IdentityMap

/**
 * JS views of CommonModel graphs for [com.asyncapi.kmp.modelina.testing.prettyFormat] / jest matchers:
 * CommonModel -> `CommonModel { own props }`, Map -> `Object { }`. Lazy and identity-cached, so shared and
 * cyclic graphs keep their shape (one view per node).
 */
internal class JsView {
    private val cache = IdentityMap<Any, Any>()

    fun wrap(value: Any?): Any? = when (value) {
        is CommonModel -> cache.getOrPut(value) { ObjectView("CommonModel", value.props, this) }
        is Map<*, *> -> cache.getOrPut(value) { ObjectView("Object", value, this) }
        is List<*> -> cache[value] ?: ArrayList<Any?>().also { copy ->
            cache[value] = copy
            value.forEach { copy.add(wrap(it)) }
        }
        else -> value
    }

    private class ObjectView(
        override val jsConstructorName: String,
        private val map: Map<*, *>,
        private val view: JsView,
    ) : JsPrettyObject {
        override fun jsProperties(): Map<String, Any?> =
            map.entries.associate { it.key.toString() to view.wrap(it.value) }
    }
}

/** `expect(actual).toEqual(expected)` with CommonModel support. */
internal fun assertJsEquals(expected: Any?, actual: Any?) {
    val view = JsView()
    assertJestEquals(view.wrap(expected), view.wrap(actual))
}

/** `expect(actual).toMatchObject(expected)` with CommonModel support. */
internal fun assertJsMatchObject(expected: Any?, actual: Any?) {
    val view = JsView()
    assertJestMatchObject(view.wrap(expected), view.wrap(actual))
}
