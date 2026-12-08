package com.asyncapi.kmp.tools.optimizer.internal

@Suppress("UNCHECKED_CAST")
internal fun Any?.asStringMap(): Map<String, Any?>? = this as? Map<String, Any?>

@Suppress("UNCHECKED_CAST")
internal fun Any?.asMutableStringMap(): MutableMap<String, Any?>? = this as? MutableMap<String, Any?>

internal fun cloneGraph(value: Any?): Any? = GraphCopier().copy(value)

@Suppress("UNCHECKED_CAST")
internal fun cloneMap(value: Any?): MutableMap<String, Any?> {
    val copied = cloneGraph(value)
    return copied as? MutableMap<String, Any?>
        ?: throw OptimizerGraphException("Expected a JSON object at document root")
}

private class GraphCopier {
    private val copies = IdentityMap<Any>()

    fun copy(value: Any?): Any? = when (value) {
        null, is String, is Boolean, is Byte, is Short, is Int, is Long, is Float, is Double -> value
        is Map<*, *> -> copyMap(value)
        is List<*> -> copyList(value)
        else -> throw OptimizerGraphException(
            "Unsupported JSON runtime type: ${value::class.simpleName ?: value::class.toString()}",
        )
    }

    private fun copyMap(source: Map<*, *>): MutableMap<String, Any?> {
        copies[source]?.let { @Suppress("UNCHECKED_CAST") return it as MutableMap<String, Any?> }
        val output = linkedMapOf<String, Any?>()
        copies[source] = output
        source.forEach { (key, value) ->
            require(key is String) { "JSON object keys must be strings" }
            output[key] = copy(value)
        }
        return output
    }

    private fun copyList(source: List<*>): MutableList<Any?> {
        copies[source]?.let { @Suppress("UNCHECKED_CAST") return it as MutableList<Any?> }
        val output = mutableListOf<Any?>()
        copies[source] = output
        source.forEach { output += copy(it) }
        return output
    }
}

internal class OptimizerGraphException(message: String) : IllegalArgumentException(message)

internal fun pathGet(root: Any?, segments: List<PathSeg>): Any? {
    var current: Any? = root
    for (seg in segments) {
        current = when (seg) {
            is PathSeg.Key -> current.asStringMap()?.get(seg.name)
            is PathSeg.Index -> indexGet(current, seg.index)
        } ?: return null
    }
    return current
}

/** JSON Pointer / lodash: a numeric segment is a list index, or a map key `"0"`, `"1"`, … */
private fun indexGet(current: Any?, index: Int): Any? = when (current) {
    is List<*> -> current.getOrNull(index)
    else -> current.asStringMap()?.get(index.toString())
}

/** lodash `_.set`: creates missing object parents. */
@Suppress("UNCHECKED_CAST")
internal fun pathSet(root: MutableMap<String, Any?>, segments: List<PathSeg>, value: Any?) {
    if (segments.isEmpty()) return
    var current: Any = root
    for (i in 0 until segments.lastIndex) {
        val seg = segments[i]
        val next = segments[i + 1]
        current = ensureChild(current, seg, next is PathSeg.Index)
    }
    when (val last = segments.last()) {
        is PathSeg.Key -> {
            val map = current as? MutableMap<String, Any?> ?: return
            map[last.name] = value
        }
        is PathSeg.Index -> indexSet(current, last.index, value)
    }
}

@Suppress("UNCHECKED_CAST")
private fun indexSet(current: Any, index: Int, value: Any?) {
    val list = current as? MutableList<Any?>
    if (list != null) {
        when {
            index in list.indices -> list[index] = value
            index == list.size -> list.add(value)
        }
        return
    }
    val map = current as? MutableMap<String, Any?> ?: return
    map[index.toString()] = value
}

internal fun pathUnset(root: Any?, segments: List<PathSeg>) {
    if (segments.isEmpty()) return
    val parent = pathGet(root, segments.dropLast(1)) ?: return
    when (val last = segments.last()) {
        is PathSeg.Key -> parent.asMutableStringMap()?.remove(last.name)
        is PathSeg.Index -> {
            val list = parent as? MutableList<*>
            if (list != null) {
                if (last.index in list.indices) list.removeAt(last.index)
            } else {
                parent.asMutableStringMap()?.remove(last.index.toString())
            }
        }
    }
}

@Suppress("UNCHECKED_CAST")
private fun ensureChild(parent: Any, seg: PathSeg, nextIsIndex: Boolean): Any {
    when (seg) {
        is PathSeg.Key -> {
            val map = parent as? MutableMap<String, Any?> ?: return parent
            val existing = map[seg.name]
            if (existing is MutableMap<*, *> || existing is MutableList<*>) return existing
            val created: Any = if (nextIsIndex) mutableListOf<Any?>() else linkedMapOf<String, Any?>()
            map[seg.name] = created
            return created
        }
        is PathSeg.Index -> {
            val list = parent as? MutableList<Any?>
            if (list != null) {
                while (list.size <= seg.index) list.add(linkedMapOf<String, Any?>())
                val existing = list[seg.index]
                if (existing is MutableMap<*, *> || existing is MutableList<*>) return existing
                val created: Any = if (nextIsIndex) mutableListOf<Any?>() else linkedMapOf<String, Any?>()
                list[seg.index] = created
                return created
            }
            val map = parent as? MutableMap<String, Any?> ?: return parent
            val key = seg.index.toString()
            val existing = map[key]
            if (existing is MutableMap<*, *> || existing is MutableList<*>) return existing
            val created: Any = if (nextIsIndex) mutableListOf<Any?>() else linkedMapOf<String, Any?>()
            map[key] = created
            return created
        }
    }
}

internal fun isEmptyContainer(value: Any?): Boolean = when (value) {
    null -> true
    is Map<*, *> -> value.isEmpty()
    is List<*> -> value.isEmpty()
    is String -> value.isEmpty()
    else -> false
}
