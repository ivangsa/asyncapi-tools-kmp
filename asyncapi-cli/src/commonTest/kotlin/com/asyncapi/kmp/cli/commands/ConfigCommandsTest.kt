package com.asyncapi.kmp.cli.commands

import com.asyncapi.kmp.cli.BuildInfo
import com.asyncapi.kmp.engine.errors.ApplicationError
import com.asyncapi.kmp.engine.errors.CliErrorCode
import com.asyncapi.kmp.cli.testing.CliResult
import com.asyncapi.kmp.cli.testing.TestWorld
import com.asyncapi.kmp.cli.testing.withWorld
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** `config *` commands (C.004) in-process with an injected home/cwd/env. */
class ConfigCommandsTest {
    private val TestWorld.contextFile get() = fs.resolve(cwd, ".asyncapi-cli")
    private val TestWorld.authFile get() = fs.resolve(fs.resolve(home, ".asyncapi"), "config.json")

    private fun JsonObject.str(key: String) = getValue(key).jsonPrimitive.content
    private fun JsonObject.data() = getValue("data").jsonObject
    private fun CliResult.code() = json.getValue("errors").jsonArray.single().jsonObject.str("code")

    private suspend fun TestWorld.fails(exit: Int, code: CliErrorCode, vararg args: String): CliResult {
        val r = run(*args)
        assertEquals(exit, r.exitCode, "${args.toList()}: ${r.stderr}${r.stdout}")
        val j = run(*args, "--json")
        assertEquals(exit, j.exitCode)
        assertEquals(code.name, j.code())
        assertEquals("error", j.json.str("status"))
        return r
    }

    // --- init ---

    @Test
    fun `context init writes an empty store at cwd by default`() = runTest {
        withWorld {
            val r = run("config", "context", "init")
            assertEquals(0, r.exitCode, r.stderr)
            assertEquals("""{"store":{}}""", read(contextFile))
            assertEquals("Context initialized at $contextFile\n", r.stdout)
        }
    }

    @Test
    fun `context init targets cwd, repo root and home`() = runTest {
        withWorld {
            fs.createDirectories(path(".git"))
            run("config", "context", "init", "./")
            assertEquals("""{"store":{}}""", read(fs.resolve(root, ".asyncapi-cli")))
            run("config", "context", "init", "~")
            assertEquals("""{"store":{}}""", read(fs.resolve(home, ".asyncapi-cli")))
            run("config", "context", "init", "whatever")
            assertEquals("""{"store":{}}""", read(contextFile))
        }
    }

    @Test
    fun `context init --json envelope`() = runTest {
        withWorld {
            val r = run("config", "context", "init", ".", "--json")
            assertEquals(0, r.exitCode)
            assertEquals(
                "{\n  \"status\": \"success\",\n  \"message\": \"Context initialized successfully.\",\n  \"data\": {\n" +
                    "    \"path\": ${jsonString(contextFile)},\n    \"created\": true,\n    \"warnings\": []\n  },\n  \"errors\": []\n}\n",
                r.stdout,
            )
        }
    }

    private fun jsonString(s: String) = com.asyncapi.kmp.engine.output.JsonText.stringify(s)

    // --- add / use / current / list / edit / remove ---

    @Test
    fun `context lifecycle writes upstream file content`() = runTest {
        withWorld {
            run("config", "context", "init")
            assertEquals(0, run("config", "context", "add", "prod", "specs/prod.yml").exitCode)
            assertEquals("""{"store":{"prod":"specs/prod.yml"}}""", read(contextFile))
            assertEquals(0, run("config", "context", "add", "dev", "dev.yml", "-s").exitCode)
            assertEquals("""{"current":"dev","store":{"prod":"specs/prod.yml","dev":"dev.yml"}}""", read(contextFile))
            assertEquals(0, run("config", "context", "use", "prod").exitCode)
            assertEquals("""{"current":"prod","store":{"prod":"specs/prod.yml","dev":"dev.yml"}}""", read(contextFile))
            assertEquals(0, run("config", "context", "edit", "dev", "other/dev.yml").exitCode)
            assertEquals("""{"current":"prod","store":{"prod":"specs/prod.yml","dev":"other/dev.yml"}}""", read(contextFile))
            assertEquals(0, run("config", "context", "remove", "prod").exitCode)
            // removing the current context drops `current`
            assertEquals("""{"store":{"dev":"other/dev.yml"}}""", read(contextFile))
        }
    }

    @Test
    fun `context add messages and json`() = runTest {
        withWorld {
            run("config", "context", "init")
            val r = run("config", "context", "add", "prod", "p.yml", "--set-current")
            assertTrue(r.stdout.startsWith("Context prod added successfully!\nYou can set it as your current context:\n  asyncapi config context use prod\n"), r.stdout)
            assertTrue(r.stdout.endsWith("\nThe newly added context, prod, is set as your current context!\n"), r.stdout)
            val j = run("config", "context", "add", "dev", "d.yml", "--json")
            assertEquals(0, j.exitCode)
            assertEquals("Context added successfully.", j.json.str("message"))
            val d = j.json.data()
            assertEquals(listOf("name", "path", "current", "contextFile", "warnings"), d.keys.toList())
            assertEquals(fs.resolve(cwd, "d.yml"), d.str("path"))
            assertEquals("false", d.str("current"))
            assertEquals(contextFile, d.str("contextFile"))
        }
    }

    @Test
    fun `context current and list`() = runTest {
        withWorld {
            run("config", "context", "init")
            run("config", "context", "add", "a", "a.yml", "-s")
            run("config", "context", "add", "b", "/abs/b.yml")
            val cur = run("config", "context", "current")
            assertEquals("a: a.yml\n", cur.stdout)
            val cj = run("config", "context", "current", "--json")
            assertEquals("Current context retrieved.", cj.json.str("message"))
            assertEquals(
                listOf("context", "contextFile", "warnings"), cj.json.data().keys.toList(),
            )
            assertEquals(fs.resolve(cwd, "a.yml"), cj.json.data().getValue("context").jsonObject.str("path"))
            assertEquals("a: a.yml\nb: /abs/b.yml\n", run("config", "context", "list").stdout)
            val lj = run("config", "context", "list", "--json").json
            assertEquals("Contexts retrieved.", lj.str("message"))
            val contexts = lj.data().getValue("contexts").jsonArray.map { it.jsonObject }
            assertEquals(listOf("a", "b"), contexts.map { it.str("name") })
            assertEquals(listOf("true", "false"), contexts.map { it.str("current") })
            assertEquals(listOf("name", "path", "current"), contexts[0].keys.toList())
        }
    }

    @Test
    fun `context edit, remove and use json data`() = runTest {
        withWorld {
            run("config", "context", "init")
            run("config", "context", "add", "a", "a.yml", "-s")
            val e = run("config", "context", "edit", "a", "b.yml", "--json").json
            assertEquals("Context edited successfully.", e.str("message"))
            assertEquals(listOf("name", "previousPath", "path", "contextFile", "warnings"), e.data().keys.toList())
            assertEquals(fs.resolve(cwd, "a.yml"), e.data().str("previousPath"))
            // editing an unknown name adds it, previousPath null
            val n = run("config", "context", "edit", "new", "n.yml", "--json").json
            assertEquals("null", n.data().getValue("previousPath").toString())
            val u = run("config", "context", "use", "new", "--json").json
            assertEquals("Current context updated.", u.str("message"))
            assertEquals(listOf("name", "path", "contextFile", "warnings"), u.data().keys.toList())
            val r = run("config", "context", "remove", "new", "--json").json
            assertEquals("Context removed successfully.", r.str("message"))
            assertEquals(listOf("name", "path", "wasCurrent", "contextFile", "warnings"), r.data().keys.toList())
            assertEquals("true", r.data().str("wasCurrent"))
            assertEquals("Context a removed successfully!\n\n", run("config", "context", "remove", "a").stdout)
        }
    }

    // --- context errors ---

    @Test
    fun `no context file`() = runTest {
        withWorld {
            val hint = "You have no context file configured.\nRun asyncapi config context init to initialize it."
            for ((unable, args) in listOf(
                "add context" to arrayOf("add", "a", "a.yml"),
                "edit context" to arrayOf("edit", "a", "a.yml"),
                "show current context" to arrayOf("current"),
                "remove context" to arrayOf("remove", "a"),
                "set the current context" to arrayOf("use", "a"),
            )) {
                val r = fails(53, CliErrorCode.CONTEXT_FILE_NOT_FOUND, "config", "context", *args)
                assertTrue("Unable to $unable. $hint" in r.stderr, r.stderr)
            }
        }
    }

    @Test
    fun `list without context file is a warning with exit 0`() = runTest {
        withWorld {
            val r = run("config", "context", "list")
            assertEquals(0, r.exitCode)
            assertTrue("Unable to list contexts. You have no context file configured." in r.stdout, r.stdout)
            val j = run("config", "context", "list", "--json").json
            assertEquals("warning", j.str("status"))
            assertEquals("No context file is configured.", j.str("message"))
            assertEquals("CONTEXT_FILE_NOT_FOUND", j.data().getValue("warnings").jsonArray.single().jsonObject.str("code"))
            assertEquals(0, j.data().getValue("contexts").jsonArray.size)
        }
    }

    @Test
    fun `empty context file`() = runTest {
        withWorld {
            run("config", "context", "init")
            for (args in listOf(arrayOf("edit", "a", "a.yml"), arrayOf("current"), arrayOf("remove", "a"), arrayOf("use", "a"))) {
                val r = fails(54, CliErrorCode.CONTEXT_FILE_EMPTY, "config", "context", *args)
                assertTrue("Context file $contextFile is empty." in r.stderr, r.stderr)
            }
            val j = run("config", "context", "list", "--json")
            assertEquals(0, j.exitCode)
            assertEquals("warning", j.json.str("status"))
            assertEquals("No contexts are configured.", j.json.str("message"))
            assertEquals("CONTEXT_FILE_EMPTY", j.json.data().getValue("warnings").jsonArray.single().jsonObject.str("code"))
        }
    }

    @Test
    fun `unknown context, duplicate, no current, invalid file`() = runTest {
        withWorld {
            run("config", "context", "init")
            run("config", "context", "add", "a", "a.yml")
            fails(55, CliErrorCode.CONTEXT_NOT_FOUND, "config", "context", "use", "zzz")
            fails(55, CliErrorCode.CONTEXT_NOT_FOUND, "config", "context", "remove", "zzz")
            val dup = fails(32, CliErrorCode.CONTEXT_ALREADY_EXISTS, "config", "context", "add", "a", "b.yml")
            assertTrue("Context with name \"a\" already exists in context file \"$contextFile\"." in dup.stderr, dup.stderr)
            val cur = fails(56, CliErrorCode.CURRENT_CONTEXT_NOT_SET, "config", "context", "current")
            assertTrue("No context is set as current.\nRun asyncapi config context to see all available options." in cur.stderr, cur.stderr)
            // an invalid file is skipped while searching; with no valid one the home file is used and rejected
            val homeFile = fs.resolve(home, ".asyncapi-cli")
            fs.writeText(contextFile, "not json")
            fs.writeText(homeFile, """{"store":{"a":1}}""")
            fails(54, CliErrorCode.CONTEXT_FILE_INVALID, "config", "context", "list")
            fs.writeText(homeFile, "not json")
            fails(54, CliErrorCode.CONTEXT_FILE_INVALID, "config", "context", "current")
        }
    }

    @Test
    fun `missing arguments exit 50`() = runTest {
        withWorld {
            for (args in listOf(arrayOf("add", "a"), arrayOf("edit"), arrayOf("remove"), arrayOf("use"))) {
                assertEquals(50, run("config", "context", *args).exitCode, args.toList().toString())
            }
            assertEquals(50, run("config", "auth", "add", "p").exitCode)
        }
    }

    @Test
    fun `init write failure exits 58`() = runTest {
        withWorld {
            fs.createDirectories(contextFile) // a directory where the file goes
            fails(58, CliErrorCode.CONFIG_WRITE_FAILED, "config", "context", "init")
        }
    }

    // --- auth add ---

    @Test
    fun `auth add writes config and reports the source`() = runTest {
        withWorld {
            val r = run("config", "auth", "add", "https://api.example.com/**", "secret", "-a", "Token", "-h", "X-Org=acme", "--header", "X-A = b ")
            assertEquals(0, r.exitCode, r.stderr)
            assertEquals(
                "{\n  \"auth\": [\n    {\n      \"pattern\": \"https://api.example.com/**\",\n      \"token\": \"secret\",\n" +
                    "      \"authType\": \"Token\",\n      \"headers\": {\n        \"X-Org\": \"acme\",\n        \"X-A\": \"b\"\n      }\n    }\n  ]\n}",
                read(authFile),
            )
            assertTrue("Auth config added for https://api.example.com/** using raw token with auth type Token\n" in r.stdout, r.stdout)
            val j = run("config", "auth", "add", "https://b.example.com/*", "\$MY_TOKEN", "--json").json
            assertEquals("Authentication config added.", j.str("message"))
            val d = j.data()
            assertEquals(listOf("pattern", "authType", "tokenSource", "headers", "configPath", "warnings"), d.keys.toList())
            assertEquals("Bearer", d.str("authType"))
            assertEquals("environment", d.str("tokenSource"))
            assertEquals(authFile, d.str("configPath"))
            // Q303: `$VAR` stored as given
            assertTrue("\"token\": \"\$MY_TOKEN\"" in read(authFile), read(authFile))
        }
    }

    @Test
    fun `auth add warns on invalid headers and keeps equals in values`() = runTest {
        withWorld {
            val r = run("config", "auth", "add", "https://a/**", "t", "-h", "bad", "-h", "K=a=b")
            assertEquals(0, r.exitCode)
            assertTrue("Warning: Ignored invalid header format: bad" in r.stderr, r.stderr)
            assertTrue("\"K\": \"a=b\"" in read(authFile), read(authFile))
        }
    }

    @Test
    fun `auth add write failure exits 58`() = runTest {
        withWorld {
            fs.createDirectories(authFile)
            fails(58, CliErrorCode.CONFIG_WRITE_FAILED, "config", "auth", "add", "https://a/**", "t")
        }
    }

    @Test
    fun `auth add then fetch resolves the env var token`() = runTest {
        withWorld {
            http.responses["https://api.example.com/v1/asyncapi.yml"] = "asyncapi: 3.0.0\n"
            http.responses["https://other.example.com/x.yml"] = "asyncapi: 3.0.0\n"
            assertEquals(0, run("config", "auth", "add", "https://api.example.com/**", "\$API_TOKEN", "-h", "X-Org=acme").exitCode)
            env.variables["API_TOKEN"] = "s3cr3t"
            newServices().input.load("https://api.example.com/v1/asyncapi.yml")
            assertEquals(
                mapOf("Authorization" to "Bearer s3cr3t", "X-Org" to "acme"), http.requests.single().headers,
            )
        }
    }

    @Test
    fun `fetch fails with the config error when the env var is unset`() = runTest {
        withWorld {
            http.responses["https://api.example.com/v1/asyncapi.yml"] = "asyncapi: 3.0.0\n"
            http.responses["https://other.example.com/x.yml"] = "asyncapi: 3.0.0\n"
            run("config", "auth", "add", "https://api.example.com/**", "\$API_TOKEN")
            val e = assertFailsWith<ApplicationError> { newServices().input.load("https://api.example.com/v1/asyncapi.yml") }
            assertEquals(CliErrorCode.CONFIG_FILE_INVALID, e.code)
            assertTrue("API_TOKEN" in e.message, e.message)
            // unrelated URLs are unaffected
            newServices().input.load("https://other.example.com/x.yml")
            assertTrue(http.requests.single().headers.isEmpty())
        }
    }

    // --- versions, analytics ---

    @Test
    fun `versions`() = runTest {
        withWorld {
            val r = run("config", "versions")
            assertEquals(0, r.exitCode)
            assertEquals(
                "\nasyncapi-cli/${BuildInfo.CLI_VERSION}\n\n  ├asyncapi-parser/${BuildInfo.PARSER_VERSION}\n" +
                    "  └asyncapi-modelina/${BuildInfo.MODELINA_VERSION}\n\nRepository: https://github.com/asyncapi/asyncapi-tools-kmp\n",
                r.stdout,
            )
            val j = run("config", "versions", "--json").json
            assertEquals("AsyncAPI tool versions retrieved.", j.str("message"))
            assertEquals(listOf("cli", "packages", "repository", "warnings"), j.data().keys.toList())
            assertEquals(BuildInfo.CLI_VERSION, j.data().getValue("cli").jsonObject.str("version"))
            assertEquals(
                listOf("asyncapi-parser", "asyncapi-modelina"),
                j.data().getValue("packages").jsonArray.map { it.jsonObject.str("name") },
            )
        }
    }

    @Test
    fun `analytics is a no-op accepting upstream flags`() = runTest {
        withWorld {
            for (flags in listOf(emptyList(), listOf("-d"), listOf("--enable"), listOf("-s"), listOf("--status", "--disable"))) {
                val r = run("config", "analytics", *flags.toTypedArray())
                assertEquals(0, r.exitCode, flags.toString())
                assertTrue("No telemetry is collected" in r.stdout, r.stdout)
            }
            val j = run("config", "analytics", "--status", "--json").json
            assertEquals("success", j.str("status"))
            assertEquals("false", j.data().str("enabled"))
            assertEquals(0, run("config", "analytics", "-h").exitCode)
            // nothing written
            assertTrue(!fs.isFile(fs.resolve(home, ".asyncapi-analytics")))
        }
    }
}
