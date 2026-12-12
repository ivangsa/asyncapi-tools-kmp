package com.asyncapi.kmp.cli.input

import com.asyncapi.kmp.engine.input.ProxySettings
import com.asyncapi.kmp.engine.errors.ApplicationError
import com.asyncapi.kmp.engine.errors.CliErrorCode
import com.asyncapi.kmp.engine.io.CliEnvironment
import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.parameters.groups.OptionGroup
import com.github.ajalt.clikt.parameters.options.option

/**
 * Shared input flags `--proxyHost`/`--proxyPort` (D30) for every command that reads a document:
 * `val proxy by ProxyOptions()` (import `clikt.parameters.groups.provideDelegate`), then `inputService.load(file, proxy.settings(env))`.
 * Both or neither: otherwise exit 42 PROXY_CONFIGURATION_INVALID (upstream oclif `dependsOn` message).
 *
 * Upstream: src/apps/cli/internal/flags/proxy.flags.ts
 */
internal class ProxyOptions : OptionGroup() {
    val proxyHost: String? by option("--proxyHost", help = "Name of the ProxyHost")
    val proxyPort: String? by option("--proxyPort", help = "Port number number for the proxyHost.")

    /** Flags + `HTTPS_PROXY`/`HTTP_PROXY`/`NO_PROXY` from [env]. */
    fun settings(env: CliEnvironment): ProxySettings = ProxySettings.resolve(proxyHost, proxyPort, env)

    override fun postValidate(context: Context) {
        super.postValidate(context)
        val missing = when {
            proxyHost != null && proxyPort == null -> "--proxyHost" to "--proxyPort"
            proxyPort != null && proxyHost == null -> "--proxyPort" to "--proxyHost"
            else -> null
        }
        if (missing != null) {
            throw ApplicationError(
                CliErrorCode.PROXY_CONFIGURATION_INVALID,
                "All of the following must be provided when using ${missing.first}: ${missing.second}",
                displayName = "Error",
            )
        }
        val port = proxyPort?.toIntOrNull()
        if (proxyPort != null && (port == null || port !in 1..65535)) {
            throw ApplicationError(
                CliErrorCode.PROXY_CONFIGURATION_INVALID,
                "Invalid --proxyPort: $proxyPort (expected 1-65535)",
                displayName = "Error",
            )
        }
    }
}
