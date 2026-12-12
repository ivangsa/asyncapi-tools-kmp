package com.asyncapi.kmp.engine.api

import kotlinx.coroutines.runBlocking

/** Blocking Java facade of [AsyncApiGeneration] (D9). */
public class BlockingAsyncApiGeneration(workingDirectory: String) {
    private val generation = AsyncApiGeneration(workingDirectory)

    @Throws(GenerationException::class)
    public fun models(request: ModelsRequest): GenerationReport = runBlocking { generation.models(request) }

    @Throws(GenerationException::class)
    public fun fromTemplate(request: TemplateRequest): GenerationReport = runBlocking { generation.fromTemplate(request) }
}
