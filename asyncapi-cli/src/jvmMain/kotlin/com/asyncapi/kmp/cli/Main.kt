package com.asyncapi.kmp.cli

import java.io.FileDescriptor
import java.io.FileOutputStream
import java.io.PrintStream
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.system.exitProcess

private object SystemIo : CliIo {
    val stdout = PrintStream(FileOutputStream(FileDescriptor.out), false, Charsets.UTF_8)
    val stderr = PrintStream(FileOutputStream(FileDescriptor.err), true, Charsets.UTF_8)

    override fun out(text: String) = stdout.print(text)
    override fun err(text: String) {
        stdout.flush()
        stderr.print(text)
    }
}

/** JVM entry point (`./gradlew :asyncapi-cli:jvmRun --args="..."`). */
suspend fun main(args: Array<String>) {
    val argv = args.asList()
    val finished = AtomicBoolean(false)
    // SIGINT: the JVM exits with 130; print the `--json` envelope like upstream.
    Runtime.getRuntime().addShutdownHook(
        Thread {
            if (!finished.get() && AsyncApiCli.isJsonRequested(argv)) {
                SystemIo.stdout.print(AsyncApiCli.interruptedOutput())
                SystemIo.stdout.flush()
            }
        },
    )
    val code = AsyncApiCli.run(argv, SystemIo)
    finished.set(true)
    SystemIo.stdout.flush()
    exitProcess(code)
}
