package com.asyncapi.kmp.engine.errors

import com.asyncapi.kmp.engine.InternalEngineApi
/**
 * Carries an [ApplicationError] out of [com.asyncapi.kmp.generator.loader.TemplateSetLoader].
 * The loader catches every [Exception] and turns it into a diagnostic (G.006). Proxy and auth failures must keep
 * their exit codes (D30), so they travel as an [Error], which that `catch` does not see.
 */
@InternalEngineApi
public class CliSignal(val error: ApplicationError) : Error(error.message, error)
