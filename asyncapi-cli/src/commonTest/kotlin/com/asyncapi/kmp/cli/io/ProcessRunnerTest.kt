package com.asyncapi.kmp.cli.io

import com.asyncapi.kmp.engine.io.findExecutable
import com.asyncapi.kmp.engine.io.hardenedGitArgs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ProcessRunnerTest {
    @Test
    fun `unix PATH lookup skips relative and empty entries`() {
        val files = setOf("./git", "bin/git", "/usr/bin/git", "/opt/git/bin/git")
        val path = ".::bin:/usr/local/bin:/usr/bin:/opt/git/bin"
        assertEquals("/usr/bin/git", findExecutable("git", path, null, windows = false) { it in files })
        assertNull(findExecutable("git", ".:bin:", null, windows = false) { it in files })
        assertNull(findExecutable("git", null, null, windows = false) { true })
    }

    @Test
    fun `windows PATH lookup uses PATHEXT and never the cwd`() {
        val files = setOf("git.exe", ".\\git.exe", "C:\\Program Files\\Git\\cmd\\git.exe", "D:\\tools\\git.cmd")
        val path = ".;;C:\\Windows;\"C:\\Program Files\\Git\\cmd\";D:\\tools"
        assertEquals(
            "C:\\Program Files\\Git\\cmd\\git.exe",
            findExecutable("git", path, ".COM;.EXE;.BAT;.CMD", windows = true) { it in files },
        )
        assertEquals("D:\\tools\\git.cmd", findExecutable("git", "D:\\tools\\", ".EXE;.CMD", windows = true) { it in files })
        // a git.exe planted in the cwd is never a candidate: only absolute PATH entries are searched
        assertNull(findExecutable("git", ".;relative\\dir;\\rooted", null, windows = true) { true })
        // no extension-less match on Windows
        assertNull(findExecutable("git", "C:\\bin", ".EXE", windows = true) { it == "C:\\bin\\git" })
        // default PATHEXT; a name with an extension is tried as-is
        assertEquals("C:\\bin\\git.exe", findExecutable("git", "C:\\bin", null, windows = true) { it == "C:\\bin\\git.exe" })
        assertEquals("C:\\bin\\git.EXE", findExecutable("git.EXE", "C:\\bin", null, windows = true) { it == "C:\\bin\\git.EXE" })
        assertEquals("\\\\srv\\share\\git.exe", findExecutable("git", "\\\\srv\\share", ".EXE", windows = true) { it == "\\\\srv\\share\\git.exe" })
    }

    @Test
    fun `program names with a path are refused`() {
        assertNull(findExecutable("./git", "/usr/bin", null, windows = false) { true })
        assertNull(findExecutable("..\\git", "C:\\bin", null, windows = true) { true })
    }

    @Test
    fun `git runs on the directory with repository commands disabled`() {
        assertEquals(
            listOf("-C", "/w/out", "-c", "core.fsmonitor=false", "-c", "core.hooksPath=/dev/null", "status", "--porcelain=v1"),
            hardenedGitArgs("/w/out", listOf("status", "--porcelain=v1")),
        )
    }
}
