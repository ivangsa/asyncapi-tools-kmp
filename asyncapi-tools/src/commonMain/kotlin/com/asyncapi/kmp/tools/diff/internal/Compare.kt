package com.asyncapi.kmp.tools.diff.internal

import com.asyncapi.kmp.tools.diff.DiffAction
import com.asyncapi.kmp.tools.diff.DiffChange
import com.asyncapi.kmp.tools.diff.ChangeType
import com.asyncapi.kmp.tools.optimizer.internal.IdentitySet

/**
 * fast-json-patch 3.1.1 `compare` (`_generate`), then the diff package's `formatDiffOutput`.
 *
 * Upstream: `node_modules/fast-json-patch` `duplex.ts` `_generate`, `helpers.ts`;
 * packages/diff/src/generateDiff.ts, helpers/diffHelpers.ts.
 */
internal fun generateDiff(first: Any?, second: Any?): List<DiffChange> {
    val patches = mutableListOf<Patch>()
    generate(first, second, patches, "", PairStack())
    return formatPatches(patches, first)
}

internal class PatchOp(
    internal val op: String,
    internal val path: String,
    internal val value: Any? = null,
)

internal fun formatAction(action: String): String = if (action == "replace") "edit" else action

internal fun getBeforeValue(first: Any?, path: String): Any? = pointerValue(first, path)

/** Upstream `setIndex`. Does not throw when the parent is missing (Q406). */
internal fun setIndex(change: MutableMap<String, Any?>, first: Any?, path: String) {
    if (isArrayIndexPath(first, path)) change["isArrayIndex"] = true
}

internal fun formatDiffOutput(ops: List<PatchOp>, first: Any?): List<DiffChange> {
    val patches = ops.map { op ->
        val kind = when (op.op) {
            "add" -> PatchKind.ADD
            "remove" -> PatchKind.REMOVE
            else -> PatchKind.REPLACE
        }
        Patch(kind, op.path, op.value)
    }
    return formatPatches(patches, first)
}

private enum class PatchKind { ADD, REMOVE, REPLACE }

private class Patch(
    val kind: PatchKind,
    val path: String,
    val value: Any?,
)

/**
 * In-progress `(mirror, obj)` pairs only. A completed pair is compared again when the same
 * nodes show up at another path (dereferenced copies and shared nodes).
 *
 * // QUIRK Q407 (fixed): re-entering a pair that is still on the stack used to recurse forever.
 */
private class PairStack {
    private val left = mutableListOf<Any?>()
    private val right = mutableListOf<Any?>()

    fun enter(a: Any?, b: Any?): Boolean {
        for (i in left.indices) {
            if (left[i] === a && right[i] === b) return false
        }
        left.add(a)
        right.add(b)
        return true
    }

    fun leave() {
        left.removeAt(left.lastIndex)
        right.removeAt(right.lastIndex)
    }
}

private fun generate(mirror: Any?, obj: Any?, patches: MutableList<Patch>, path: String, stack: PairStack) {
    if (mirror === obj) return
    // QUIRK Q410 (fixed): Object.keys of a number/string/null is empty, so two different
    // non-containers produced no patch. One replace at this path.
    if (!isContainer(mirror) && !isContainer(obj)) {
        if (!jsEqual(mirror, obj)) patches.add(Patch(PatchKind.REPLACE, path, deepClone(obj)))
        return
    }
    if (!stack.enter(mirror, obj)) return
    try {
        val oldKeys = objectKeys(mirror)
        val newKeys = objectKeys(obj)
        var deleted = false
        for (t in oldKeys.indices.reversed()) {
            val key = oldKeys[t]
            val oldVal = valueAt(mirror, key)
            if (hasOwn(obj, key)) {
                val newVal = valueAt(obj, key)
                if (isContainer(oldVal) && isContainer(newVal) && (oldVal is List<*>) == (newVal is List<*>)) {
                    generate(oldVal, newVal, patches, path + "/" + escapePointer(key), stack)
                } else if (!jsEqual(oldVal, newVal)) {
                    patches.add(Patch(PatchKind.REPLACE, path + "/" + escapePointer(key), deepClone(newVal)))
                }
            } else if ((mirror is List<*>) == (obj is List<*>)) {
                patches.add(Patch(PatchKind.REMOVE, path + "/" + escapePointer(key), null))
                deleted = true
            } else {
                patches.add(Patch(PatchKind.REPLACE, path, deepClone(obj)))
            }
        }
        if (!deleted && newKeys.size == oldKeys.size) return
        for (key in newKeys) {
            if (!hasOwn(mirror, key)) {
                patches.add(Patch(PatchKind.ADD, path + "/" + escapePointer(key), deepClone(valueAt(obj, key))))
            }
        }
    } finally {
        stack.leave()
    }
}

private fun formatPatches(patches: List<Patch>, first: Any?): List<DiffChange> {
    val output = mutableListOf<DiffChange>()
    for (patch in patches) {
        val action = when (patch.kind) {
            PatchKind.ADD -> DiffAction.ADD
            PatchKind.REMOVE -> DiffAction.REMOVE
            PatchKind.REPLACE -> DiffAction.EDIT
        }
        val arrayIndex = isArrayIndexPath(first, patch.path)
        val beforePresent = patch.kind == PatchKind.REMOVE || patch.kind == PatchKind.REPLACE
        val afterPresent = patch.kind == PatchKind.REPLACE || patch.kind == PatchKind.ADD
        // QUIRK Q406 (fixed): getValueByPointer threw when a parent was missing. before is null.
        val before = if (beforePresent) deepClone(pointerValue(first, patch.path)) else null
        val after = if (afterPresent) patch.value else null
        output.add(
            DiffChange(
                action = action,
                path = patch.path,
                type = ChangeType.UNCLASSIFIED,
                isArrayIndex = arrayIndex,
                beforeValue = before,
                beforePresent = beforePresent,
                afterValue = after,
                afterPresent = afterPresent,
            ),
        )
    }
    return output
}

private fun isContainer(value: Any?): Boolean = value is Map<*, *> || value is List<*>

private fun objectKeys(value: Any?): List<String> = when (value) {
    is List<*> -> List(value.size) { it.toString() }
    is Map<*, *> -> value.keys.map { it.toString() }
    else -> emptyList()
}

private fun hasOwn(value: Any?, key: String): Boolean = when (value) {
    is List<*> -> {
        val index = canonicalIndex(key) ?: return false
        index in value.indices
    }
    is Map<*, *> -> value.containsKey(key)
    else -> false
}

private fun valueAt(value: Any?, key: String): Any? = when (value) {
    is List<*> -> value[canonicalIndex(key) ?: return null]
    is Map<*, *> -> value[key]
    else -> null
}

/** `^(0|[1-9][0-9]*)$`. QUIRK Q408 (fixed): upstream `Number()` accepted `""`, `"01"`, `"1e2"`. */
private fun canonicalIndex(segment: String): Int? {
    if (segment.isEmpty()) return null
    if (segment.length > 1 && segment[0] == '0') return null
    for (c in segment) {
        if (c !in '0'..'9') return null
    }
    return segment.toIntOrNull()
}

private fun isArrayIndexPath(first: Any?, path: String): Boolean {
    val parts = path.split('/')
    val last = parts.lastOrNull() ?: return false
    if (canonicalIndex(last) == null) return false
    val parentPath = parts.dropLast(1).joinToString("/")
    return pointerValue(first, parentPath) is List<*>
}

/**
 * JSON pointer walk. Missing segments return null. Does not throw (Q406).
 * Unescape is `~1` then `~0`, matching fast-json-patch.
 */
private fun pointerValue(root: Any?, path: String): Any? {
    if (path.isEmpty()) return root
    val parts = path.split('/')
    var current = root
    for (i in 1 until parts.size) {
        val key = unescapePointer(parts[i])
        current = when (current) {
            is Map<*, *> -> if (current.containsKey(key)) current[key] else return null
            is List<*> -> {
                val index = canonicalIndex(key) ?: return null
                if (index !in current.indices) return null
                current[index]
            }
            else -> return null
        }
    }
    return current
}

private fun escapePointer(key: String): String {
    if ('/' !in key && '~' !in key) return key
    return key.replace("~", "~0").replace("/", "~1")
}

private fun unescapePointer(key: String): String = key.replace("~1", "/").replace("~0", "~")

/** JavaScript `===` for JSON leaves. Containers are not equal by value. */
private fun jsEqual(a: Any?, b: Any?): Boolean {
    if (a === b) return true
    if (a == null || b == null) return false
    if (a is Number && b is Number) return a.toDouble() == b.toDouble()
    if (a is String && b is String) return a == b
    if (a is Boolean && b is Boolean) return a == b
    return false
}

/**
 * `JSON.parse(JSON.stringify(value))`: shared nodes are copied again, `NaN`/`Infinity` become null.
 *
 * // QUIRK Q407 (fixed): a cycle made `JSON.stringify` throw. The back-edge is null.
 */
private fun deepClone(value: Any?, stack: IdentitySet = IdentitySet()): Any? = when (value) {
    null -> null
    is String, is Boolean -> value
    is Double, is Float -> {
        val n = value.toDouble()
        if (n.isNaN() || n.isInfinite()) null else value
    }
    is Number -> value
    is Map<*, *> -> {
        if (stack.contains(value)) {
            null
        } else {
            stack.add(value)
            try {
                val copy = LinkedHashMap<String, Any?>(value.size)
                for ((key, child) in value) copy[key.toString()] = deepClone(child, stack)
                copy
            } finally {
                stack.remove(value)
            }
        }
    }
    is List<*> -> {
        if (stack.contains(value)) {
            null
        } else {
            stack.add(value)
            try {
                value.map { deepClone(it, stack) }
            } finally {
                stack.remove(value)
            }
        }
    }
    else -> value.toString()
}
