package com.asyncapi.kmp.tools.diff.internal

import com.asyncapi.kmp.tools.diff.Classifier
import com.asyncapi.kmp.tools.diff.DiffAction
import com.asyncapi.kmp.tools.diff.DiffChange
import com.asyncapi.kmp.tools.diff.DiffOverrideInvalidError
import com.asyncapi.kmp.tools.optimizer.internal.JsonText

/**
 * Version check, rule-table lookup, and `categorizeChanges`.
 *
 * Upstream: packages/diff/src/helpers/diffHelpers.ts, classifierHelpers.ts, classifier.ts,
 * categorizeChanges.ts, mergeStandard.ts, standard.ts.
 */

internal fun documentMajorVersion(document: Any?): String? {
    if (document !is Map<*, *>) return null
    if (!document.containsKey("asyncapi") || document["asyncapi"] == null) {
        // QUIRK Q409 (fixed): a missing `asyncapi` used to throw on `.split`. Both missing → comparable, v3 table.
        return ""
    }
    val version = document["asyncapi"]
    if (version !is String) return null
    return version.substringBefore('.')
}

internal fun incompatibleDocuments(first: Any?, second: Any?): Boolean {
    val left = documentMajorVersion(first)
    val right = documentMajorVersion(second)
    if (left == null || right == null) return true
    return left != right
}

internal fun standardFor(document: Any?): LinkedHashMap<String, Classifier> {
    val major = documentMajorVersion(document)
    return if (major == "2") Standards.v2() else Standards.v3()
}

/** `Object.assign`: existing keys stay put, new keys append. */
internal fun mergeStandard(standard: MutableMap<String, Classifier>, overrides: Map<String, Classifier>) {
    for ((path, classifier) in overrides) {
        if (path.isBlank()) throw DiffOverrideInvalidError()
        standard[path] = classifier
    }
}

/** Compact `JSON.stringify` of a rule table. Classifier key order is add, remove, edit. */
internal fun standardJson(standard: Map<String, Classifier>): String {
    val sb = StringBuilder()
    sb.append('{')
    var first = true
    for ((path, classifier) in standard) {
        if (!first) sb.append(',')
        first = false
        sb.append(JsonText.stringify(path))
        sb.append(":{")
        sb.append("\"add\":").append(JsonText.stringify(classifier.add.wire))
        sb.append(",\"remove\":").append(JsonText.stringify(classifier.remove.wire))
        sb.append(",\"edit\":").append(JsonText.stringify(classifier.edit.wire))
        sb.append('}')
    }
    sb.append('}')
    return sb.toString()
}

/**
 * Last segment becomes `*`.
 *
 * // QUIRK Q411 (fixed): upstream popped the caller's array. This copies it.
 */
internal fun changeLastElementToPlaceholder(path: List<String>): String {
    val copy = path.toMutableList()
    if (copy.isNotEmpty()) copy.removeAt(copy.lastIndex)
    copy.add("*")
    return copy.joinToString("/")
}

internal fun generateClassifierPath(standard: Map<String, Classifier>, path: String): String? {
    val pathArray = path.split('/').toMutableList()
    for (i in pathArray.indices) {
        val segment = pathArray.subList(0, i + 1).toList()
        val pathSegment = segment.joinToString("/")
        if (pathSegment.isEmpty()) continue
        if (pathSegment in standard) continue
        val starred = changeLastElementToPlaceholder(segment)
        if (starred !in standard) return null
        pathArray[i] = "*"
    }
    val joined = pathArray.joinToString("/")
    return joined.ifEmpty { null }
}

internal fun classify(standard: Map<String, Classifier>, path: String): Classifier {
    val classifierPath = generateClassifierPath(standard, path) ?: return Classifier.unclassified()
    return standard[classifierPath] ?: Classifier.unclassified()
}

internal fun categorize(standard: Map<String, Classifier>, diffs: List<DiffChange>): List<DiffChange> =
    diffs.map { diff ->
        val classifier = classify(standard, diff.path)
        val type = when (diff.action) {
            DiffAction.ADD -> classifier.add
            DiffAction.REMOVE -> classifier.remove
            DiffAction.EDIT -> classifier.edit
        }
        DiffChange(
            action = diff.action,
            path = diff.path,
            type = type,
            isArrayIndex = diff.isArrayIndex,
            beforeValue = diff.before(),
            beforePresent = diff.hasBefore(),
            afterValue = diff.after(),
            afterPresent = diff.hasAfter(),
        )
    }
