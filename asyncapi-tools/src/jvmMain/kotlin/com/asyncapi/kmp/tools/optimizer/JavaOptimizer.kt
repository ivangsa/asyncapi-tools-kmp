package com.asyncapi.kmp.tools.optimizer

import kotlinx.coroutines.runBlocking
import kotlin.jvm.JvmOverloads

/**
 * Blocking Java facade of [Optimizer] (D9), same pattern as `JavaAsyncApiParser`.
 *
 * Upstream: packages/optimizer/src/Optimizer.ts
 */
public class JavaOptimizer public constructor(input: Any?) {
    private val optimizer = Optimizer(input)

    /** Blocking [Optimizer.getReport]. */
    public fun getReport(): List<Report> = runBlocking { optimizer.getReport() }

    /** See [Optimizer.getOptimizedDocument]. */
    @JvmOverloads
    public fun getOptimizedDocument(options: OptimizerOptions = OptimizerOptions()): String =
        optimizer.getOptimizedDocument(options)

    /** See [Optimizer.getOptimizedDocumentMap]. */
    @JvmOverloads
    public fun getOptimizedDocumentMap(options: OptimizerOptions = OptimizerOptions()): Map<String, Any?> =
        optimizer.getOptimizedDocumentMap(options)
}
