package com.asyncapi.kmp.cli

private external val process: dynamic

private object NodeIo : CliIo {
    override fun out(text: String) {
        process.stdout.write(text)
    }

    override fun err(text: String) {
        process.stderr.write(text)
    }
}

/** Node entry point (`binaries.executable()`). */
suspend fun main() {
    @Suppress("UNCHECKED_CAST")
    val argv = (process.argv as Array<String>).drop(2)
    val onSigint: () -> Unit = {
        if (AsyncApiCli.isJsonRequested(argv)) process.stdout.write(AsyncApiCli.interruptedOutput())
        process.exit(130)
    }
    process.once("SIGINT", onSigint)
    val code = AsyncApiCli.run(argv, NodeIo)
    process.removeListener("SIGINT", onSigint)
    // exitCode (not exit()) so pending stdout writes are flushed
    process.exitCode = code
}
