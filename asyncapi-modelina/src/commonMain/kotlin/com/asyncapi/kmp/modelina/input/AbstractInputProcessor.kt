package com.asyncapi.kmp.modelina.input

import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import com.asyncapi.kmp.modelina.metamodel.ProcessorOptions

/** Synchronous `process` (D8). */
public abstract class AbstractInputProcessor {
    public companion object {
        public const val MODELGEN_INFFERED_NAME: String = "x-modelgen-inferred-name"
    }

    public abstract fun process(input: Any?, options: ProcessorOptions? = null): InputMetaModel

    public abstract fun shouldProcess(input: Any?): Boolean
}
