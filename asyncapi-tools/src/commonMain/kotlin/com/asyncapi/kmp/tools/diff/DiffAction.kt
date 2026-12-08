package com.asyncapi.kmp.tools.diff

/**
 * What happened at a JSON pointer: a value was added, removed, or edited.
 *
 * Upstream: packages/diff/src/types.ts (`ActionType`). `replace` from the patch is [EDIT].
 */
public enum class DiffAction(public val wire: String) {
    ADD("add"),
    REMOVE("remove"),
    EDIT("edit"),
}
