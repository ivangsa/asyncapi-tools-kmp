package com.asyncapi.kmp.tools.optimizer

/**
 * Kind of change a reporter proposes for one node.
 *
 * Upstream: packages/optimizer/src/Optimizer.ts (`Action`)
 */
public enum class Action {
    Move,
    Reuse,
    Remove,
    ;

    /** Upstream string: `move` / `reuse` / `remove`. */
    public val id: String
        get() = when (this) {
            Move -> "move"
            Reuse -> "reuse"
            Remove -> "remove"
        }

    public companion object {
        public fun fromId(id: String): Action = when (id) {
            "move" -> Move
            "reuse" -> Reuse
            "remove" -> Remove
            else -> throw IllegalArgumentException("Unknown optimizer action: $id")
        }
    }
}
