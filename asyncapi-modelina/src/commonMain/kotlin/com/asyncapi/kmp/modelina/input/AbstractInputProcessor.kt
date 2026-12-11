package com.asyncapi.kmp.modelina.input

import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import com.asyncapi.kmp.modelina.metamodel.ProcessorOptions

/** Synchronous `process` (D8); [processResolvingRefs] for input that still has `$ref`s (D5). */
public abstract class AbstractInputProcessor {
    public companion object {
        public const val MODELGEN_INFFERED_NAME: String = "x-modelgen-inferred-name"

        /** Base URI of in-memory input (json-schema-ref-parser-kmp default): only local and absolute refs resolve. */
        public const val DEFAULT_BASE_URI: String = "memory://anonymous"
    }

    public abstract fun process(input: Any?, options: ProcessorOptions? = null): InputMetaModel

    /**
     * Like [process], but `$ref`s of [input] are dereferenced first (json-schema-ref-parser-kmp) where the processor
     * supports it; default: [process].
     *
     * @param baseUri URI of the file [input] was read from (e.g. a `file:` URI); relative external references resolve
     *   against it. Default [DEFAULT_BASE_URI]: local and absolute references only (never the current directory, OQ17)
     */
    public open suspend fun processResolvingRefs(
        input: Any?,
        options: ProcessorOptions? = null,
        baseUri: String = DEFAULT_BASE_URI,
    ): InputMetaModel = process(input, options)

    public abstract fun shouldProcess(input: Any?): Boolean
}
