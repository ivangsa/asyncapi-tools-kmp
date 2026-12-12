package com.asyncapi.kmp.cli.config

import com.asyncapi.kmp.engine.config.ContextStore
import com.asyncapi.kmp.engine.errors.ApplicationError
import com.asyncapi.kmp.engine.errors.CliErrorCode
import com.asyncapi.kmp.cli.testing.TestWorld
import com.asyncapi.kmp.cli.testing.withWorld
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class ContextStoreTest {
    private val TestWorld.homeFile get() = fs.resolve(home, ".asyncapi-cli")

    private fun TestWorld.store() = ContextStore(fs, env)

    private fun fails(code: CliErrorCode, block: () -> Unit): ApplicationError {
        val e = assertFailsWith<ApplicationError> { block() }
        assertEquals(code, e.code, e.message)
        assertEquals("ContextError", e.displayName)
        return e
    }

    @Test
    fun `context file round trip in upstream format`(): Unit = withWorld {
        val path = store().init("~")
        assertEquals(homeFile, path)
        assertEquals("""{"store":{}}""", read(homeFile))

        store().add("a", "specs/a.yml")
        store().add("b", "./b.yaml")
        assertEquals("""{"store":{"a":"specs/a.yml","b":"./b.yaml"}}""", read(homeFile))

        store().use("b")
        assertEquals("""{"current":"b","store":{"a":"specs/a.yml","b":"./b.yaml"}}""", read(homeFile))
        val current = store().current()
        assertEquals("b", current.current)
        assertEquals("./b.yaml", current.context)

        store().edit("a", "x.json")
        assertEquals("x.json", store().contextPath("a"))

        store().remove("b")
        assertEquals("""{"store":{"a":"x.json"}}""", read(homeFile))
        assertNull(store().load().current)
    }

    @Test
    fun `init targets`(): Unit = withWorld {
        assertEquals(fs.resolve(cwd, ".asyncapi-cli"), store().init("."))
        assertEquals(fs.resolve(cwd, ".asyncapi-cli"), store().init("some/dir"))
        assertEquals(homeFile, store().init(home))
    }

    @Test
    fun `init dot-slash writes at the git repository root`(): Unit = withWorld {
        fs.createDirectories(fs.resolve(root, ".git"))
        val sub = fs.resolve(cwd, "a/b")
        fs.createDirectories(sub)
        val nested = ContextStore(fs, com.asyncapi.kmp.cli.testing.FakeEnvironment(sub, home))
        assertEquals(fs.resolve(root, ".asyncapi-cli"), nested.init("./"))
    }

    @Test
    fun `context file is looked up from cwd up to the repository root, then home`(): Unit = withWorld {
        fs.createDirectories(fs.resolve(cwd, ".git"))
        val sub = fs.resolve(cwd, "a/b")
        fs.createDirectories(sub)
        fs.writeText(homeFile, """{"store":{"h":"h.yml"}}""")
        val env = com.asyncapi.kmp.cli.testing.FakeEnvironment(sub, home)
        assertEquals(homeFile, ContextStore(fs, env).path)

        // invalid files are skipped
        write("a/.asyncapi-cli", """{"nope":1}""")
        assertEquals(homeFile, ContextStore(fs, env).path)

        write(".asyncapi-cli", """{"store":{"repo":"r.yml"}}""")
        assertEquals(fs.resolve(cwd, ".asyncapi-cli"), ContextStore(fs, env).path)
        assertEquals("r.yml", ContextStore(fs, env).contextPath("repo"))

        // above the repository root: not searched
        fs.writeText(fs.resolve(root, ".asyncapi-cli"), """{"store":{}}""")
        assertEquals(fs.resolve(cwd, ".asyncapi-cli"), ContextStore(fs, env).path)
    }

    @Test
    fun `custom context file name and location`(): Unit = withWorld {
        env.variables["CUSTOM_CONTEXT_FILENAME"] = "ctx.json"
        env.variables["CUSTOM_CONTEXT_FILE_LOCATION"] = root
        assertEquals(fs.resolve(root, "ctx.json"), store().path)
        fs.writeText(fs.resolve(home, "ctx.json"), """{"store":{}}""")
        assertEquals(fs.resolve(home, "ctx.json"), store().path)
    }

    @Test
    fun `missing context file exits 53`(): Unit = withWorld {
        assertEquals(53, fails(CliErrorCode.CONTEXT_FILE_NOT_FOUND) { store().load() }.exitCode)
        fails(CliErrorCode.CONTEXT_FILE_NOT_FOUND) { store().add("a", "a.yml") }
    }

    @Test
    fun `wrong format exits 54`(): Unit = withWorld {
        for (text in listOf("{", "[]", """{"current":"a"}""", """{"store":{"a":1}}""", """{"a":1,"b":2,"store":{}}""")) {
            fs.writeText(homeFile, text)
            val e = fails(CliErrorCode.CONTEXT_FILE_INVALID) { store().load() }
            assertEquals(54, e.exitCode)
            assertEquals(ContextStore.wrongFormat(homeFile), e.message)
        }
    }

    @Test
    fun `empty context file exits 54`(): Unit = withWorld {
        fs.writeText(homeFile, """{"store":{}}""")
        for (op in listOf<() -> Unit>({ store().remove("a") }, { store().current() }, { store().use("a") }, { store().edit("a", "b") })) {
            val e = fails(CliErrorCode.CONTEXT_FILE_EMPTY, op)
            assertEquals("Context file \"$homeFile\" is empty.", e.message)
        }
    }

    @Test
    fun `existing context exits 32`(): Unit = withWorld {
        fs.writeText(homeFile, """{"store":{"a":"a.yml"}}""")
        val e = fails(CliErrorCode.CONTEXT_ALREADY_EXISTS) { store().add("a", "b.yml") }
        assertEquals(32, e.exitCode)
        assertEquals("Context with name \"a\" already exists in context file \"$homeFile\".", e.message)
    }

    @Test
    fun `unknown context exits 55 and no current exits 56`(): Unit = withWorld {
        fs.writeText(homeFile, """{"store":{"a":"a.yml"}}""")
        fails(CliErrorCode.CONTEXT_NOT_FOUND) { store().use("x") }
        fails(CliErrorCode.CONTEXT_NOT_FOUND) { store().remove("x") }
        assertEquals(56, fails(CliErrorCode.CURRENT_CONTEXT_NOT_SET) { store().current() }.exitCode)
    }

    @Test
    fun `write failure exits 58`(): Unit = withWorld {
        val blocked = fs.resolve(cwd, "file")
        fs.writeText(blocked, "x")
        val env = com.asyncapi.kmp.cli.testing.FakeEnvironment(fs.resolve(blocked, "sub"), home)
        assertEquals(58, fails(CliErrorCode.CONFIG_WRITE_FAILED) { ContextStore(fs, env).init(".") }.exitCode)
    }
}
