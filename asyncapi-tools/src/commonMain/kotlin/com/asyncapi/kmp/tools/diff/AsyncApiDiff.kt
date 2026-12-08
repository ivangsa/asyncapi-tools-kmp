package com.asyncapi.kmp.tools.diff

import com.asyncapi.kmp.tools.diff.internal.formatValue

/**
 * Classified diff. JSON callers read [documentMap]. [getOutputText] and the `*Text` methods are the
 * string forms (`JSON.stringify` without spaces, `yaml.dump`, or Markdown).
 *
 * [breaking], [nonBreaking], and [unclassified] are the typed lists. The string forms render the
 * change array itself: YAML is not wrapped in `changes`, Markdown is the list (a `{changes}` wrapper
 * is unwrapped only by [getOutputText]).
 *
 * Upstream: packages/diff/src/asyncapidiff.ts
 */
public class AsyncApiDiff internal constructor(
    public val changes: List<DiffChange>,
    private val renderedChanges: List<Map<String, Any?>>,
    private val options: DiffOptions,
) {
    internal constructor(changes: List<DiffChange>, options: DiffOptions) : this(
        changes,
        changes.map { it.toMap() },
        options,
    )

    /**
     * Fixture constructor. Keeps the parsed key order (wrapper specs stringify a hand-built object).
     * Changes without an `action` stay in [renderedChanges] only.
     */
    internal constructor(output: Map<String, Any?>, options: DiffOptions) : this(
        changes = output.changeMaps().mapNotNull { it.toDiffChangeOrNull() },
        renderedChanges = output.changeMaps(),
        options = options,
    )

    /** `{changes: [...]}` in upstream key order. */
    public fun documentMap(): Map<String, Any?> = linkedMapOf("changes" to renderedChanges)

    public fun breaking(): List<DiffChange> = changes.filter { it.type == ChangeType.BREAKING }

    public fun nonBreaking(): List<DiffChange> = changes.filter { it.type == ChangeType.NON_BREAKING }

    public fun unclassified(): List<DiffChange> = changes.filter { it.type == ChangeType.UNCLASSIFIED }

    public fun getOutputText(): String = formatValue(documentMap(), options)

    public fun breakingText(): String = formatValue(mapsOf(ChangeType.BREAKING), options)

    public fun nonBreakingText(): String = formatValue(mapsOf(ChangeType.NON_BREAKING), options)

    public fun unclassifiedText(): String = formatValue(mapsOf(ChangeType.UNCLASSIFIED), options)

    /** Rendered change objects, optionally filtered by the wire `type`. Used by wrapper specs. */
    internal fun renderedList(typeWire: String? = null): List<Map<String, Any?>> =
        if (typeWire == null) renderedChanges else renderedChanges.filter { it["type"] == typeWire }

    private fun mapsOf(type: ChangeType): List<Map<String, Any?>> =
        renderedChanges.filter { it["type"] == type.wire }
}

private fun Map<String, Any?>.changeMaps(): List<Map<String, Any?>> {
    val raw = this["changes"] as? List<*> ?: return emptyList()
    return raw.mapNotNull { item ->
        @Suppress("UNCHECKED_CAST")
        item as? Map<String, Any?>
    }
}

private fun Map<String, Any?>.toDiffChangeOrNull(): DiffChange? {
    val action = DiffAction.entries.find { it.wire == this["action"] } ?: return null
    val type = ChangeType.fromWire(this["type"] as? String ?: return null) ?: return null
    val path = this["path"] as? String ?: return null
    val arrayIndex = this["isArrayIndex"] == true
    val beforePresent = containsKey("before")
    val afterPresent = containsKey("after")
    return DiffChange(
        action = action,
        path = path,
        type = type,
        isArrayIndex = arrayIndex,
        beforeValue = this["before"],
        beforePresent = beforePresent,
        afterValue = this["after"],
        afterPresent = afterPresent,
    )
}
