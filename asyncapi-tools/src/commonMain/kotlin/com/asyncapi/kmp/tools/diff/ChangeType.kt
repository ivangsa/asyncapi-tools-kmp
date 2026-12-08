package com.asyncapi.kmp.tools.diff

/**
 * How a change is classified.
 *
 * Upstream: packages/diff/src/constants.ts
 */
public enum class ChangeType(public val wire: String) {
    BREAKING("breaking"),
    NON_BREAKING("non-breaking"),
    UNCLASSIFIED("unclassified"),
    ;

    public companion object {
        /** Wire value (`breaking`, `non-breaking`, `unclassified`), or null. */
        public fun fromWire(value: String): ChangeType? = entries.find { it.wire == value }
    }
}
