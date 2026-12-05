package com.asyncapi.kmp.modelina.util

private val ids: dynamic = js("new WeakMap()")
private var nextId = 1

/** Objects get a stable sequential id via a WeakMap; JS primitives (strings, numbers) can't be WeakMap keys. */
internal actual fun identityHashCode(value: Any): Int {
    val t = jsTypeOf(value)
    if (t != "object" && t != "function") return value.hashCode()
    val existing = ids.get(value)
    if (existing != undefined) return existing.unsafeCast<Int>()
    val id = nextId++
    ids.set(value, id)
    return id
}
