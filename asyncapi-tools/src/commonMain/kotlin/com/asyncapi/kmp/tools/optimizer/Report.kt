package com.asyncapi.kmp.tools.optimizer

import kotlin.jvm.JvmOverloads

/**
 * One proposed change. [path] and [target] are lodash-style paths built from JSON-pointer
 * segments (a key that contains `.` stays one segment; Q400).
 *
 * Upstream: packages/optimizer/src/types.ts (`ReportElement`)
 */
public data class ReportElement @JvmOverloads constructor(
    public val path: String,
    public val action: Action,
    public val target: String? = null,
)

/**
 * One reporter's result. v2: a list of these (not a map keyed by name).
 *
 * Upstream: packages/optimizer/src/types.ts (`Report`)
 */
public data class Report(
    public val type: String,
    public val elements: List<ReportElement>,
)
