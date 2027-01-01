package com.asyncapi.kmp.generator.testing

import com.asyncapi.kmp.generator.GenerationResult
import com.asyncapi.kmp.generator.TemplateGenerator
import com.asyncapi.kmp.parser.AsyncApiDiagnostic

/** [GenerationResult.diagnostics] without the warnings of Modelina: the corpus documents have some, e.g. a schema used twice. */
internal val GenerationResult.ownDiagnostics: List<AsyncApiDiagnostic>
    get() = diagnostics.filter { it.code != TemplateGenerator.MODELS_WARNING }
