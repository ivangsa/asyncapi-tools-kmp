package com.asyncapi.kmp.cli.errors

/**
 * Carries an [ApplicationError] out of [com.asyncapi.kmp.generator.loader.TemplateSetLoader].
 * The loader catches every [Exception] and turns it into a diagnostic (G.006). Proxy and auth failures must keep
 * their exit codes (D30), so they travel as an [Error], which that `catch` does not see.
 */
internal class CliSignal(val error: ApplicationError) : Error(error.message, error)
