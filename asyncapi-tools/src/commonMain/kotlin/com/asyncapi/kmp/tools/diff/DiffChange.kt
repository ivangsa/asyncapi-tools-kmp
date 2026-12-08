package com.asyncapi.kmp.tools.diff

/**
 * One change. Not a data class: [before] and [after] may be cyclic document graphs.
 *
 * [hasBefore] / [hasAfter] are false when the upstream object omits the field
 * (`add` has no before, `remove` has no after). A present JSON null has the flag set and a null value.
 *
 * Upstream: packages/diff/src/types.ts (`DiffOutputItem`)
 */
public class DiffChange internal constructor(
    public val action: DiffAction,
    public val path: String,
    public val type: ChangeType,
    public val isArrayIndex: Boolean,
    private val beforeValue: Any?,
    private val beforePresent: Boolean,
    private val afterValue: Any?,
    private val afterPresent: Boolean,
) {
    public fun hasBefore(): Boolean = beforePresent
    public fun before(): Any? = beforeValue
    public fun hasAfter(): Boolean = afterPresent
    public fun after(): Any? = afterValue

    /** Map-contract object in upstream key order: action, path, isArrayIndex?, before?, after?, type. */
    public fun toMap(): Map<String, Any?> {
        val map = LinkedHashMap<String, Any?>()
        map["action"] = action.wire
        map["path"] = path
        if (isArrayIndex) map["isArrayIndex"] = true
        if (beforePresent) map["before"] = beforeValue
        if (afterPresent) map["after"] = afterValue
        map["type"] = type.wire
        return map
    }
}
