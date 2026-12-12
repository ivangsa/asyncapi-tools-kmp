package com.asyncapi.kmp.engine.io

import com.asyncapi.kmp.engine.InternalEngineApi
/** One finished process. [exitCode] is `-1` when the program could not be started. */
@InternalEngineApi
public class ProcessResult(val exitCode: Int, val stdout: String, val stderr: String)

/**
 * Runs a program (git, for the output-directory rule). No shell. Platform runners resolve [command] with
 * [findExecutable] (PATH only, never the working directory) and run it from [cwd].
 */
@InternalEngineApi
public fun interface ProcessRunner {
    fun run(command: String, args: List<String>, cwd: String): ProcessResult
}

@InternalEngineApi
public expect fun platformProcessRunner(): ProcessRunner

/**
 * Absolute path of the program [name] found on [path] (the `PATH` value), `null` when absent. Never looks in the
 * working directory: relative and empty `PATH` entries are skipped (on Windows, `CreateProcess` and libuv search the
 * cwd first, so a `git.exe` planted in the output directory would run). Windows: `;`-separated, quotes stripped, and
 * [name] is tried with each [pathExt] extension (`PATHEXT`, default `.COM;.EXE;.BAT;.CMD`) unless it already has one.
 */
@InternalEngineApi
public fun findExecutable(
    name: String,
    path: String?,
    pathExt: String?,
    windows: Boolean,
    isFile: (String) -> Boolean,
): String? {
    if (name.isEmpty() || '/' in name || '\\' in name) return null
    val separator = if (windows) ';' else ':'
    val candidates = if (windows) {
        val extensions = (pathExt?.takeIf { it.isNotBlank() } ?: ".COM;.EXE;.BAT;.CMD")
            .split(';').map { it.trim() }.filter { it.startsWith(".") }
        if (extensions.any { name.endsWith(it, ignoreCase = true) }) listOf(name) else extensions.map { name + it.lowercase() }
    } else {
        listOf(name)
    }
    for (raw in path.orEmpty().split(separator)) {
        val dir = raw.trim().removeSurrounding("\"")
        if (!isAbsolute(dir, windows)) continue
        val base = dir.trimEnd('/', '\\')
        for (candidate in candidates) {
            val full = base + (if (windows) "\\" else "/") + candidate
            if (isFile(full)) return full
        }
    }
    return null
}

private fun isAbsolute(dir: String, windows: Boolean): Boolean =
    if (windows) {
        (dir.length >= 3 && dir[0].isLetter() && dir[1] == ':' && (dir[2] == '\\' || dir[2] == '/')) || dir.startsWith("\\\\")
    } else {
        dir.startsWith("/")
    }

/**
 * `git` arguments that run [args] on [dir] (`-C`) without executing anything the repository configures:
 * `core.fsmonitor=false` (a configured fsmonitor command runs on `git status`) and `core.hooksPath=/dev/null` (no
 * hooks; Git for Windows maps `/dev/null` too, and any missing directory means no hooks). Run it from a neutral cwd.
 */
@InternalEngineApi
public fun hardenedGitArgs(dir: String, args: List<String>): List<String> =
    listOf("-C", dir, "-c", "core.fsmonitor=false", "-c", "core.hooksPath=/dev/null") + args
