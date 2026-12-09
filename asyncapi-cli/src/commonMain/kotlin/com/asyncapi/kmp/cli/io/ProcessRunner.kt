package com.asyncapi.kmp.cli.io

/** One finished process. [exitCode] is `-1` when the program could not be started. */
internal class ProcessResult(val exitCode: Int, val stdout: String, val stderr: String)

/** Runs a program (git, for the output-directory rule). No shell. */
internal fun interface ProcessRunner {
    fun run(command: String, args: List<String>, cwd: String): ProcessResult
}

internal expect fun platformProcessRunner(): ProcessRunner
