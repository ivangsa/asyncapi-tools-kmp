@file:JvmName("ModelinaBlocking")

package com.asyncapi.kmp.modelina.generators

import com.asyncapi.kmp.modelina.generators.cplusplus.CplusplusGenerator
import com.asyncapi.kmp.modelina.generators.rust.RustCompleteModelOptions
import com.asyncapi.kmp.modelina.generators.rust.RustGenerator
import com.asyncapi.kmp.modelina.input.AbstractInputProcessor
import com.asyncapi.kmp.modelina.input.InputProcessor
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import com.asyncapi.kmp.modelina.metamodel.OutputModel
import com.asyncapi.kmp.modelina.metamodel.ProcessorOptions
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ExecutionException
import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.startCoroutine

// Blocking variants of the suspend `*ResolvingRefs` entry points, for Java (D8, D9). From Java:
// `ModelinaBlocking.generateCompleteModelsResolvingRefsBlocking(generator, input, completeOptions)`.
// Stdlib only (`startCoroutine` + `CompletableFuture`): kotlinx-coroutines is not a dependency of this module.

/** [AbstractGenerator.processResolvingRefs], blocking the calling thread. */
@JvmOverloads
public fun AbstractGenerator<*, *, *, *>.processResolvingRefsBlocking(input: Any?, baseUri: String = AbstractInputProcessor.DEFAULT_BASE_URI): InputMetaModel =
    blocking { processResolvingRefs(input, baseUri) }

/** [AbstractGenerator.generateResolvingRefs], blocking the calling thread. */
@JvmOverloads
public fun AbstractGenerator<*, *, *, *>.generateResolvingRefsBlocking(input: Any?, baseUri: String = AbstractInputProcessor.DEFAULT_BASE_URI): List<OutputModel> =
    blocking { generateResolvingRefs(input, baseUri) }

/** [AbstractGenerator.generateCompleteModelsResolvingRefs], blocking the calling thread. */
@JvmOverloads
public fun <CO> AbstractGenerator<*, *, *, CO>.generateCompleteModelsResolvingRefsBlocking(
    input: Any?,
    completeOptions: CO,
    baseUri: String = AbstractInputProcessor.DEFAULT_BASE_URI,
): List<OutputModel> = blocking { generateCompleteModelsResolvingRefs(input, completeOptions, baseUri) }

/** [AbstractGenerator.generateToFilesResolvingRefs], blocking the calling thread. */
@JvmOverloads
public fun <CO> AbstractGenerator<*, *, *, CO>.generateToFilesResolvingRefsBlocking(
    input: Any?,
    outputDirectory: String,
    completeOptions: CO,
    baseUri: String = AbstractInputProcessor.DEFAULT_BASE_URI,
): List<OutputModel> = blocking { generateToFilesResolvingRefs(input, outputDirectory, completeOptions, baseUri) }

/** [CplusplusGenerator.generateCompleteModelsResolvingRefs] (no complete-model options), blocking the calling thread. */
@JvmOverloads
public fun CplusplusGenerator.generateCompleteModelsResolvingRefsBlocking(input: Any?, baseUri: String = AbstractInputProcessor.DEFAULT_BASE_URI): List<OutputModel> =
    blocking { generateCompleteModelsResolvingRefs(input, baseUri) }

/** [CplusplusGenerator.generateToFilesResolvingRefs] (no complete-model options), blocking the calling thread. */
@JvmOverloads
public fun CplusplusGenerator.generateToFilesResolvingRefsBlocking(
    input: Any?,
    outputDirectory: String,
    baseUri: String = AbstractInputProcessor.DEFAULT_BASE_URI,
): List<OutputModel> = blocking { generateToFilesResolvingRefs(input, outputDirectory, baseUri) }

/** [RustGenerator.generateToPackageResolvingRefs], blocking the calling thread. */
@JvmOverloads
public fun RustGenerator.generateToPackageResolvingRefsBlocking(
    input: Any?,
    outputDirectory: String,
    completeOptions: RustCompleteModelOptions = RustCompleteModelOptions(),
    baseUri: String = AbstractInputProcessor.DEFAULT_BASE_URI,
): List<OutputModel> = blocking { generateToPackageResolvingRefs(input, outputDirectory, completeOptions, baseUri) }

/** [InputProcessor.processResolvingRefs], blocking the calling thread. */
@JvmOverloads
public fun InputProcessor.processResolvingRefsBlocking(
    input: Any?,
    options: ProcessorOptions? = null,
    baseUri: String = AbstractInputProcessor.DEFAULT_BASE_URI,
): InputMetaModel = blocking { processResolvingRefs(input, options, baseUri) }

/** [AbstractInputProcessor.processResolvingRefs], blocking the calling thread. */
@JvmOverloads
public fun AbstractInputProcessor.processResolvingRefsBlocking(
    input: Any?,
    options: ProcessorOptions? = null,
    baseUri: String = AbstractInputProcessor.DEFAULT_BASE_URI,
): InputMetaModel = blocking { processResolvingRefs(input, options, baseUri) }

/** Runs [block] and waits for its result; its exceptions are rethrown as is. */
private fun <T> blocking(block: suspend () -> T): T {
    val result = CompletableFuture<T>()
    block.startCoroutine(Continuation(EmptyCoroutineContext) { outcome -> outcome.fold(result::complete, result::completeExceptionally) })
    return try {
        result.get()
    } catch (e: ExecutionException) {
        throw e.cause ?: e
    }
}
