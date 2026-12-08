@file:JvmName("AsyncApiDiffs")

package com.asyncapi.kmp.tools.diff

import com.asyncapi.kmp.tools.diff.internal.categorize
import com.asyncapi.kmp.tools.diff.internal.generateDiff
import com.asyncapi.kmp.tools.diff.internal.incompatibleDocuments
import com.asyncapi.kmp.tools.diff.internal.mergeStandard
import com.asyncapi.kmp.tools.diff.internal.standardFor
import kotlin.jvm.JvmName
import kotlin.jvm.JvmOverloads

/**
 * Diff two parsed AsyncAPI documents (map-contract values). Does not parse and does not load.
 *
 * A breaking change does not throw and does not exit. Callers (the CLI, C.016) map
 * [AsyncApiDiff.breaking] to exit code 17.
 *
 * [DiffOptions.overrides] replaces rule-table entries for this call only.
 *
 * Upstream: packages/diff/src/main.ts (`diff`)
 */
@JvmOverloads
public fun diff(first: Any?, second: Any?, options: DiffOptions = DiffOptions()): AsyncApiDiff {
    if (incompatibleDocuments(first, second)) throw DiffVersionMismatchError()
    val standard = standardFor(first)
    if (options.overrides.isNotEmpty()) mergeStandard(standard, options.overrides)
    val changes = categorize(standard, generateDiff(first, second))
    return AsyncApiDiff(changes, options)
}
