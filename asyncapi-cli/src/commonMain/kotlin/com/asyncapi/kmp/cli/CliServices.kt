package com.asyncapi.kmp.cli

import com.asyncapi.kmp.cli.config.AuthStore
import com.asyncapi.kmp.cli.config.ContextStore
import com.asyncapi.kmp.cli.input.InputService
import com.asyncapi.kmp.cli.input.LoaderFactory
import com.asyncapi.kmp.cli.io.CliEnvironment
import com.asyncapi.kmp.cli.io.FileSystem
import com.asyncapi.kmp.cli.io.platformEnvironment
import com.asyncapi.kmp.cli.io.platformFileSystem
import com.asyncapi.kmp.cli.io.ProxyRouting
import com.asyncapi.kmp.cli.io.platformLoaders
import com.asyncapi.kmp.cli.io.platformProxyRouting
import com.asyncapi.kmp.cli.io.ProcessRunner
import com.asyncapi.kmp.cli.io.TemplateTransport
import com.asyncapi.kmp.cli.io.platformProcessRunner
import com.asyncapi.kmp.cli.io.platformTemplateTransport

/**
 * Per-run I/O services for commands (D30): environment, file system, context/auth stores, input resolution.
 * Platform mains use [platform]; tests inject a temp home/cwd, fake HTTP loaders and proxy routing.
 */
internal class CliServices(
    val env: CliEnvironment,
    val fs: FileSystem,
    val loaderFactory: LoaderFactory = LoaderFactory { auth, proxy -> platformLoaders(auth, proxy) },
    /** `git` for the `--force-write` rule (OQ27(8)); tests inject a fake. */
    val processes: ProcessRunner = platformProcessRunner(),
    /** Template-set downloads (OQ28); tests inject a fake. */
    val templateTransport: TemplateTransport = platformTemplateTransport(),
    /** Proxy refusal check for template downloads only (JSRP loaders take their proxy from [loaderFactory]). */
    val proxyRouting: ProxyRouting = platformProxyRouting(),
) {
    val contexts: ContextStore by lazy { ContextStore(fs, env) }
    val auth: AuthStore by lazy { AuthStore(fs, env) }
    val input: InputService by lazy { InputService(this) }

    companion object {
        fun platform(): CliServices = CliServices(platformEnvironment(), platformFileSystem())
    }
}
