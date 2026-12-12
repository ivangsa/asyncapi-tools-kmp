package com.asyncapi.kmp.engine.generator

import com.asyncapi.kmp.engine.InternalEngineApi
import com.asyncapi.kmp.engine.errors.ApplicationError
import com.asyncapi.kmp.engine.errors.CliErrorCode
import com.asyncapi.kmp.engine.io.FileFailure
import com.asyncapi.kmp.engine.io.FileSystem
import com.asyncapi.kmp.engine.io.FileSystemException
import com.asyncapi.kmp.engine.io.ProcessResult
import com.asyncapi.kmp.engine.io.ProcessRunner
import com.asyncapi.kmp.engine.io.hardenedGitArgs

/**
 * Upstream `verifyTargetDir` (OQ27(8)), which [com.asyncapi.kmp.generator.GeneratorOutput.directory] does not apply
 * (it only rejects a non-empty directory).
 *
 * A directory inside a git work tree may be written when `git status` has no unstaged or untracked changes, or when
 * the output directory itself is gitignored. Anything else that is not empty is refused. `--force-write` skips this.
 * Staged-only changes are allowed. `git` missing is treated as "not a repository" (the empty-directory rule remains).
 * `git` comes from PATH only and runs from [neutralCwd] with `-C <dir>` and [hardenedGitArgs]: the output directory
 * may hold a planted `git.exe` or a repository config that runs commands (fsmonitor, hooks).
 *
 * Upstream: generator `lib/generator.js` `verifyTargetDir`.
 */
@InternalEngineApi
public class OutputSafety(
    private val fs: FileSystem,
    private val processes: ProcessRunner,
    private val neutralCwd: String,
) {
    /**
     * `null` when [dir] (absolute) may be written. [display] is the path shown in the error (the `-o` value).
     * Creates [dir] when it is missing (upstream `mkdirp` before the check).
     */
    fun rejection(dir: String, display: String): String? {
        ensureDirectory(dir, display)
        val inside = git(dir, listOf("rev-parse", "--is-inside-work-tree"))
        if (inside == null || inside.exitCode != 0 || inside.stdout.trim() != "true") {
            return if (fs.children(dir).isNotEmpty()) notEmpty(display) else null
        }
        if (ignored(dir)) return null
        val status = git(dir, listOf("status", "--porcelain=v1", "--untracked-files=normal"))
        if (status == null) return if (fs.children(dir).isNotEmpty()) notEmpty(display) else null
        if (status.exitCode != 0) {
            val detail = status.stderr.trim().ifEmpty { "exit ${status.exitCode}" }
            return "\"$display\" is in a git repository but git status failed: $detail. Use --force-write to skip this rule."
        }
        return if (hasUnstaged(status.stdout)) unstaged(display) else null
    }

    private fun ignored(dir: String): Boolean {
        val prefix = git(dir, listOf("rev-parse", "--show-prefix"))
            ?.takeIf { it.exitCode == 0 }
            ?.stdout
            ?.trim()
            ?.trim('/')
            ?.trim('\\')
            .orEmpty()
        if (prefix.isEmpty()) return false
        val root = git(dir, listOf("rev-parse", "--show-toplevel"))?.takeIf { it.exitCode == 0 }?.stdout?.trim()
            ?: return false
        val check = git(root, listOf("check-ignore", "-q", "--", prefix)) ?: return false
        return check.exitCode == 0
    }

    private fun ensureDirectory(dir: String, display: String) {
        try {
            when {
                fs.isDirectory(dir) -> return
                fs.isFile(dir) -> throw ApplicationError(
                    CliErrorCode.DIRECTORY_CREATE_FAILED,
                    "\"$display\" is a file, not a directory.",
                    details = linkedMapOf("path" to dir),
                )
                else -> fs.createDirectories(dir)
            }
        } catch (e: ApplicationError) {
            throw e
        } catch (e: FileSystemException) {
            val code = when (e.failure) {
                FileFailure.PERMISSION_DENIED -> CliErrorCode.FILE_PERMISSION_DENIED
                else -> CliErrorCode.DIRECTORY_CREATE_FAILED
            }
            throw ApplicationError(code, "Could not create output directory \"$display\": ${e.message}", linkedMapOf("path" to dir), cause = e)
        }
    }

    /** `git` on [dir]; `null` when `git` cannot be started. */
    private fun git(dir: String, args: List<String>): ProcessResult? {
        val result = processes.run("git", hardenedGitArgs(dir, args), neutralCwd)
        return result.takeIf { it.exitCode >= 0 }
    }

    private fun notEmpty(display: String) =
        "\"$display\" is not an empty directory. You might override your work. To skip this rule, please make your code a git repository or use the --force-write flag (not recommended)."

    private fun unstaged(display: String) =
        "\"$display\" is in a git repository with unstaged changes. Please commit your changes before proceeding or add proper directory to .gitignore file. You can also use the --force-write flag to skip this rule (not recommended)."
}

/**
 * `git status --porcelain=v1`: untracked (`??`) or a work-tree column other than space.
 * Staged-only (`M `, `A `) is allowed. A file with both staged and unstaged edits (`MM`) is not.
 */
@InternalEngineApi
public fun hasUnstaged(porcelain: String): Boolean {
    for (raw in porcelain.lineSequence()) {
        val line = raw.trimEnd('\r')
        if (line.length < 2) continue
        if (line[0] == '?' && line[1] == '?') return true
        val workTree = line[1]
        if (workTree != ' ' && workTree != '?') return true
    }
    return false
}
