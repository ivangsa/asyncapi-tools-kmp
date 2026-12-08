package com.asyncapi.kmp.tools.optimizer.internal

/**
 * Cycle-safe deep equality and canonical hash of map-contract values.
 *
 * Upstream `compareComponents` skips `x-*` only while walking the first object
 * (`isExtension` in the `for...in x` loop). `backwardsCheck` then requires every
 * key of `y` (including extra `x-*`) to exist on `x`. Extra extensions on `x`
 * are ignored; extra extensions on `y` make the objects unequal.
 *
 * Upstream: packages/optimizer/src/utils/Helpers.ts (`compareComponents`, `isEqual`)
 */
internal fun compareComponents(x: Any?, y: Any?): Boolean {
    if (x === y) return true
    return compareComponents(x, y, IdentityMap())
}

/**
 * @param referentialEqualityCheck if true, identity OR structure; if false, structure AND not identity.
 */
internal fun isEqual(component1: Any?, component2: Any?, referentialEqualityCheck: Boolean): Boolean {
    if (referentialEqualityCheck) {
        return component1 === component2 || compareComponents(component1, component2)
    }
    return component1 !== component2 && compareComponents(component1, component2)
}

private fun compareComponents(x: Any?, y: Any?, pairing: IdentityMap<Any>): Boolean {
    if (x === y) return true
    if (x == null || y == null) return false
    if (x is Map<*, *> && y is Map<*, *>) {
        val prev = pairing[x]
        if (prev != null) return prev === y
        pairing[x] = y
        return compareMaps(x, y, pairing)
    }
    if (x is List<*> && y is List<*>) {
        val prev = pairing[x]
        if (prev != null) return prev === y
        pairing[x] = y
        if (x.size != y.size) return false
        return x.indices.all { compareComponents(x[it], y[it], pairing) }
    }
    return scalarEquals(x, y)
}

private fun compareMaps(x: Map<*, *>, y: Map<*, *>, pairing: IdentityMap<Any>): Boolean {
    for ((p, xv) in x) {
        if (p !is String) continue
        if (isExtension(p)) continue
        if (!y.containsKey(p)) return false
        val yv = y[p]
        if (xv === yv) continue
        if (xv != null && yv != null && scalarEquals(xv, yv) && xv !is Map<*, *> && xv !is List<*>) continue
        if (xv is Map<*, *> || xv is List<*> || yv is Map<*, *> || yv is List<*>) {
            if (!compareComponents(xv, yv, pairing)) return false
        } else if (!scalarEquals(xv, yv)) {
            return false
        }
    }
    // Upstream backwardsCheck: do not skip x-* on y.
    for ((p, _) in y) {
        if (p !is String) continue
        if (!x.containsKey(p)) return false
    }
    return true
}

internal fun canonicalHash(value: Any?): Int = canonicalHash(value, IdentitySet())

private fun canonicalHash(value: Any?, visited: IdentitySet): Int = when (value) {
    null -> 0
    is Boolean -> if (value) 1 else 2
    is String -> value.hashCode()
    is Number -> value.toDouble().hashCode()
    is Map<*, *> -> {
        if (!visited.add(value)) return 0
        var h = 1
        for ((k, v) in value) {
            if (k !is String || isExtension(k)) continue
            h = 31 * h + k.hashCode()
            h = 31 * h + canonicalHash(v, visited)
        }
        visited.remove(value)
        h
    }
    is List<*> -> {
        if (!visited.add(value)) return 0
        var h = 1
        for (item in value) h = 31 * h + canonicalHash(item, visited)
        visited.remove(value)
        h
    }
    else -> value.hashCode()
}

internal fun isExtension(fieldName: String): Boolean = fieldName.startsWith("x-")

private fun scalarEquals(a: Any?, b: Any?): Boolean = when {
    a is Number && b is Number -> a.toDouble() == b.toDouble() || (a.toDouble().isNaN() && b.toDouble().isNaN())
    else -> a == b
}
