package com.asyncapi.kmp.cli.io

@JsModule("node:child_process")
private external object NodeChildProcess {
    fun spawnSync(command: String, args: Array<String>, options: dynamic): dynamic
}

internal actual fun platformProcessRunner(): ProcessRunner = ProcessRunner { command, args, cwd ->
    val options = js("({})")
    options.encoding = "utf8"
    options.cwd = cwd
    val result = NodeChildProcess.spawnSync(command, args.toTypedArray(), options)
    val error = result.error
    if (error != null) {
        val message = error.message as? String
        ProcessResult(-1, "", message ?: "cannot run $command")
    } else {
        val code = (result.status as? Number)?.toInt() ?: -1
        ProcessResult(code, (result.stdout as? String).orEmpty(), (result.stderr as? String).orEmpty())
    }
}
