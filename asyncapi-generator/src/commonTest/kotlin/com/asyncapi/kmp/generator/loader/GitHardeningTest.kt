package com.asyncapi.kmp.generator.loader

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GitHardeningTest {
    @Test
    fun `option-like or exotic git specs are rejected`() {
        assertNull(GitSpec.parse("git+https://host.example/org/repo.git#--upload-pack=touch x"))
        assertNull(GitSpec.parse("git+https://host.example/org/repo.git#-b"))
        assertNull(GitSpec.parse("git+https://host.example/org/-repo.git"))
        assertNull(GitSpec.parse("git+https://-host/org/repo.git"))
        assertNull(GitSpec.parse("git+https://host.example/org/repo.git#a..b"))
        assertNull(GitSpec.parse("git+https://host.example/org/repo.git#a b"))
        assertNotNull(GitSpec.parse("git+https://host.example:8443/org/repo.git#release/1.2:sets/sdk"))
    }

    @Test
    fun `clone args put -- before url and disable hooks`() {
        val args = gitCloneArgs("https://h/o/r.git", "v1", "/tmp/x")
        assertEquals(listOf("--", "https://h/o/r.git", "/tmp/x"), args.takeLast(3))
        assertTrue("core.hooksPath=/dev/null" in args)
        assertTrue("core.fsmonitor=false" in args)
    }

    @Test
    fun `git is resolved from absolute PATH entries only`() {
        val files = setOf("/usr/bin/git", "./git", "C:/Git/cmd\\git.exe", "git.exe")
        assertNull(findGit(".:bin", null, windows = false) { it in files })
        assertEquals("/usr/bin/git", findGit("bin:/usr/bin", null, windows = false) { it in files })
        assertNull(findGit(";.;relative", ".EXE", windows = true) { it in files })
        assertEquals("C:/Git/cmd\\git.exe", findGit("relative;\"C:/Git/cmd\"", ".EXE;.CMD", windows = true) { it in files })
    }
}
