// Derived from ZenWave dsl-kotlin `io.zenwave360.language.utils.JSONPath` (MIT License,
// Copyright (c) 2022-2026 ZenWave's Authors and Contributors), ported by the same author (D35).
package com.asyncapi.kmp.parser.jsonpath

import com.asyncapi.kmp.parser.IdentitySet
import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic

/**
 * Basic JSONPath over map-contract values (`Map<String, Any?>`, `List<Any?>`, primitives), e.g. a resolved AsyncAPI document.
 *
 * Syntax: `$` root (optional), `.name`, `['name']`/`["name"]`, `[0]`, `[*]`/`.*` (list elements or map values),
 * `..name` recursive descent, `[?(@.a.b == 'x')]` filters (see below). Segment-less access of a missing node yields
 * the default (`null` when none); nothing here throws on non-matching input.
 *
 * Filters apply to list elements or map values. A filter is `||` of `&&` of terms; a term is `@.path` (present and
 * non-null) or `@.path <op> literal` with `==`, `!=`, `<`, `<=`, `>`, `>=`; literals are `'str'`, `"str"`, numbers,
 * `true`, `false`, `null`. Numbers compare by value; maps and lists are never compared (no `equals`, D-graph rule).
 *
 * Result shape (as upstream): a path without wildcard/filter/descent returns the node itself; `[*]`, filters and `..`
 * return a flat list, where list results of the remaining path are spliced in and missing (null) results dropped.
 *
 * Graph-safe: resolved documents can be cyclic. `..` visits every container once, tracked by identity, so a node
 * reachable several times (shared or cyclic) is matched once.
 *
 * Upstream: zenwave dsl-kotlin io/zenwave360/language/utils/JSONPath.kt
 */
public object JSONPath {

    /** Node at [path] or `null` when absent. The caller picks `T` (unchecked, as upstream). */
    @JvmStatic
    public fun <T> get(source: Any?, path: String): T? = get(source, path, null)

    /** Node at [path] or [defaultValue] when absent or [source] is `null`. */
    @JvmStatic
    @Suppress("UNCHECKED_CAST")
    public fun <T> get(source: Any?, path: String, defaultValue: T): T {
        if (source == null) return defaultValue
        val segments = JsonPathParser.parse(path) ?: return defaultValue
        return evaluate(source, segments) as T? ?: defaultValue
    }

    /** Matches of [path] as a flat list (a single non-list node is wrapped, none = empty). */
    @JvmStatic
    public fun getAll(source: Any?, path: String): List<Any?> = when (val r = get<Any?>(source, path)) {
        null -> emptyList()
        is List<*> -> r
        else -> listOf(r)
    }

    /** String at [path]; `null` unless it is a [String]. */
    @JvmStatic
    @JvmOverloads
    public fun getString(source: Any?, path: String, defaultValue: String? = null): String? =
        get<Any?>(source, path) as? String ?: defaultValue

    /** Boolean at [path]; `null` unless it is a [Boolean]. */
    @JvmStatic
    @JvmOverloads
    public fun getBoolean(source: Any?, path: String, defaultValue: Boolean? = null): Boolean? =
        get<Any?>(source, path) as? Boolean ?: defaultValue

    /** Number at [path]; `null` unless it is a [Number]. */
    @JvmStatic
    @JvmOverloads
    public fun getNumber(source: Any?, path: String, defaultValue: Number? = null): Number? =
        get<Any?>(source, path) as? Number ?: defaultValue

    /** Object at [path]; `null` unless it is a [Map]. */
    @JvmStatic
    @JvmOverloads
    @Suppress("UNCHECKED_CAST")
    public fun getMap(source: Any?, path: String, defaultValue: Map<String, Any?>? = null): Map<String, Any?>? =
        get<Any?>(source, path) as? Map<String, Any?> ?: defaultValue

    /** Array at [path]; `null` unless it is a [List]. */
    @JvmStatic
    @JvmOverloads
    @Suppress("UNCHECKED_CAST")
    public fun getList(source: Any?, path: String, defaultValue: List<Any?>? = null): List<Any?>? =
        get<Any?>(source, path) as? List<Any?> ?: defaultValue

    /**
     * Sets [value] on every node addressed by [path] in mutable maps/lists: the last segment is a name, index or
     * wildcard (`$.a.b`, `$.a[0]`, `$.a[*]`); parents may use wildcards and filters but not `..`.
     * Existing list indexes are replaced, `index == size` appends. Missing parents are not created.
     * Returns `true` when at least one node was set. Read-only containers are skipped.
     */
    @JvmStatic
    @Suppress("UNCHECKED_CAST")
    public fun set(source: Any?, path: String, value: Any?): Boolean {
        val segments = JsonPathParser.parse(path) ?: return false
        if (segments.isEmpty() || segments.any { it is Segment.Descent }) return false
        val last = segments.last()
        val parents = selectNodes(source, segments.dropLast(1))
        var changed = false
        for (parent in parents) {
            when {
                last is Segment.Key && parent is MutableMap<*, *> -> {
                    (parent as MutableMap<String, Any?>)[last.name] = value
                    changed = true
                }
                last is Segment.Index && parent is MutableList<*> -> {
                    val list = parent as MutableList<Any?>
                    if (last.index in 0 until list.size) {
                        list[last.index] = value
                        changed = true
                    } else if (last.index == list.size) {
                        list.add(value)
                        changed = true
                    }
                }
                last is Segment.Wildcard && parent is MutableList<*> -> {
                    val list = parent as MutableList<Any?>
                    for (i in list.indices) list[i] = value
                    changed = changed || list.isNotEmpty()
                }
                last is Segment.Wildcard && parent is MutableMap<*, *> -> {
                    val map = parent as MutableMap<String, Any?>
                    for (k in map.keys.toList()) map[k] = value
                    changed = changed || map.isNotEmpty()
                }
            }
        }
        return changed
    }

    // ---- evaluation (upstream semantics) -------------------------------------------------------------------

    private fun evaluate(current: Any?, segments: List<Segment>, from: Int = 0): Any? {
        if (current == null || from >= segments.size) return current
        return when (val segment = segments[from]) {
            is Segment.Descent -> {
                val results = mutableListOf<Any?>()
                if (from + 1 < segments.size) collectRecursive(current, segments, from + 1, results, IdentitySet())
                else results.add(current)
                splice(results)
            }
            is Segment.Wildcard -> children(current)?.let { each(it, segments, from) }
            is Segment.Filter -> children(current)?.filter { segment.matches(it) }?.let { each(it, segments, from) }
            is Segment.Index -> (current as? List<*>)?.getOrNull(segment.index)?.let { evaluate(it, segments, from + 1) }
            is Segment.Key -> (current as? Map<*, *>)?.get(segment.name)?.let { evaluate(it, segments, from + 1) }
        }
    }

    /** Remaining path on each child. Nothing left: the children themselves (a list is returned as is). */
    private fun each(items: List<Any?>, segments: List<Segment>, from: Int): List<Any?> =
        if (from + 1 >= segments.size) items
        else splice(items.mapNotNull { evaluate(it, segments, from + 1) })

    private fun children(node: Any?): List<Any?>? = when (node) {
        is List<*> -> node
        is Map<*, *> -> node.values.toList()
        else -> null
    }

    private fun splice(results: List<Any?>): List<Any?> = results.flatMap { if (it is List<*>) it else listOf(it) }

    private fun collectRecursive(
        current: Any?,
        segments: List<Segment>,
        from: Int,
        results: MutableList<Any?>,
        visited: IdentitySet,
    ) {
        if (current == null) return
        if ((current is Map<*, *> || current is List<*>) && !visited.add(current)) return
        when (val direct = evaluate(current, segments, from)) {
            null -> {}
            is List<*> -> results.addAll(direct)
            else -> results.add(direct)
        }
        when (current) {
            is Map<*, *> -> current.values.forEach { collectRecursive(it, segments, from, results, visited) }
            is List<*> -> current.forEach { collectRecursive(it, segments, from, results, visited) }
        }
    }

    // ---- node selection (no flattening), used by set ---------------------------------------------------------

    private fun selectNodes(root: Any?, segments: List<Segment>): List<Any?> {
        var nodes = listOf(root)
        for (segment in segments) {
            nodes = nodes.flatMap { node ->
                when (segment) {
                    is Segment.Key -> listOfNotNull((node as? Map<*, *>)?.get(segment.name))
                    is Segment.Index -> listOfNotNull((node as? List<*>)?.getOrNull(segment.index))
                    is Segment.Wildcard -> children(node).orEmpty().filterNotNull()
                    is Segment.Filter -> children(node).orEmpty().filter { segment.matches(it) }
                    is Segment.Descent -> emptyList()
                }
            }
        }
        return nodes.filterNotNull()
    }

    internal fun navigate(node: Any?, names: List<String>): Any? {
        var current = node
        for (name in names) {
            current = when (current) {
                is Map<*, *> -> current[name]
                is List<*> -> name.toIntOrNull()?.let { current.getOrNull(it) }
                else -> null
            } ?: return null
        }
        return current
    }
}
