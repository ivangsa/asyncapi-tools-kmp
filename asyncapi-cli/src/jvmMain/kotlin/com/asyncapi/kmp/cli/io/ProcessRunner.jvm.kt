package com.asyncapi.kmp.cli.io

import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException

internal actual fun platformProcessRunner(): ProcessRunner = ProcessRunner { command, args, cwd ->
    try {
        val process = ProcessBuilder(listOf(command) + args)
            .directory(File(cwd))
            .redirectErrorStream(false)
            .start()
        val out = ByteArrayOutputStream()
        val err = ByteArrayOutputStream()
        val stdoutReader = Thread { process.inputStream.copyTo(out) }
        val stderrReader = Thread { process.errorStream.copyTo(err) }
        stdoutReader.start()
        stderrReader.start()
        val code = process.waitFor()
        stdoutReader.join()
        stderrReader.join()
        ProcessResult(code, out.toString(Charsets.UTF_8), err.toString(Charsets.UTF_8))
    } catch (e: IOException) {
        ProcessResult(-1, "", e.message ?: "cannot run $command")
    }
}
