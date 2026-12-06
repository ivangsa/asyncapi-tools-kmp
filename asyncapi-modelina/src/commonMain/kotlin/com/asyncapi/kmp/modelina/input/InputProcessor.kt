package com.asyncapi.kmp.modelina.input

import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import com.asyncapi.kmp.modelina.metamodel.ProcessorOptions

/**
 * Main input processor which figures out the type of input it receives and delegates the processing into separate
 * individual processors: the first of [processors] whose `shouldProcess` accepts the input, else [defaultProcessor].
 *
 * Upstream: src/processors/InputProcessor.ts. The constructor-injected list replaces `setProcessor`/`getProcessors`
 * (D20); the default processor always exists.
 *
 * @property processors checked in order
 * @property defaultProcessor used when no processor accepts the input (JSON Schema)
 */
public class InputProcessor(
    public val processors: List<AbstractInputProcessor> = defaultProcessors(),
    public val defaultProcessor: AbstractInputProcessor = JsonSchemaInputProcessor(),
) {
    /** The processor code which delegates the processing to the correct implementation. */
    public fun process(input: Any?, options: ProcessorOptions? = null): InputMetaModel =
        processorFor(input).process(input, options)

    /**
     * Like [process], but JSON Schema input handled by a [JsonSchemaInputProcessor] gets its `$ref`s resolved first
     * ([JsonSchemaInputProcessor.processResolvingRefs], D5/D8).
     */
    public suspend fun processResolvingRefs(input: Any?, options: ProcessorOptions? = null): InputMetaModel =
        when (val processor = processorFor(input)) {
            is JsonSchemaInputProcessor -> processor.processResolvingRefs(input, options)
            else -> processor.process(input, options)
        }

    private fun processorFor(input: Any?): AbstractInputProcessor =
        processors.firstOrNull { it.shouldProcess(input) } ?: defaultProcessor

    public companion object {
        /**
         * Built-in processors besides the default (upstream order: asyncapi, swagger, openapi, typescript, avro, xsd).
         * TypeScript/XSD are excluded (D3). Avro is registered but processes only with `ProcessorOptions.avro` (D22).
         */
        public fun defaultProcessors(): List<AbstractInputProcessor> = listOf(AvroSchemaInputProcessor())
    }
}
