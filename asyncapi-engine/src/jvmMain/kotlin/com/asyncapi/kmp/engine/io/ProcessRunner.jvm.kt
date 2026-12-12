package com.asyncapi.kmp.engine.io

import com.asyncapi.kmp.engine.InternalEngineApi
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException

@InternalEngineApi
public actual fun platformProcessRunner(): ProcessRunner = ProcessRunner { command, args, cwd ->
    val executable = findExecutable(
        command,
        System.getenv("PATH"),
        System.getenv("PATHEXT"),
        File.separatorChar == '\\',
    ) { File(it).isFile }
        ?: return@ProcessRunner ProcessResult(-1, "", "cannot run $command: not found on PATH")
    try {
        val process = ProcessBuilder(listOf(executable) + args)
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
