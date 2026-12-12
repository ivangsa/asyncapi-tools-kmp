package com.asyncapi.kmp.engine.io

import com.asyncapi.kmp.engine.InternalEngineApi
@JsModule("node:child_process")
private external object NodeChildProcess {
    fun spawnSync(command: String, args: Array<String>, options: dynamic): dynamic
}

@InternalEngineApi
public actual fun platformProcessRunner(): ProcessRunner = ProcessRunner { command, args, cwd ->
    val env = platformEnvironment()
    val fs = platformFileSystem()
    val windows = js("process.platform") as String == "win32"
    // libuv searches the cwd before PATH on Windows: always spawn an absolute path.
    val executable = findExecutable(command, env.variable("PATH"), env.variable("PATHEXT"), windows) { fs.isFile(it) }
        ?: return@ProcessRunner ProcessResult(-1, "", "cannot run $command: not found on PATH")
    val options = js("({})")
    options.encoding = "utf8"
    options.cwd = cwd
    val result = NodeChildProcess.spawnSync(executable, args.toTypedArray(), options)
    val error = result.error
    if (error != null) {
        val message = error.message as? String
        ProcessResult(-1, "", message ?: "cannot run $command")
    } else {
        val code = (result.status as? Number)?.toInt() ?: -1
        ProcessResult(code, (result.stdout as? String).orEmpty(), (result.stderr as? String).orEmpty())
    }
}
