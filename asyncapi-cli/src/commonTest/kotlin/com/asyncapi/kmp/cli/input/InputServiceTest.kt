package com.asyncapi.kmp.cli.input

import com.asyncapi.kmp.engine.CliServices
import com.asyncapi.kmp.engine.config.AuthEntry
import com.asyncapi.kmp.engine.input.ProxySettings
import com.asyncapi.kmp.engine.input.ProxySource
import com.asyncapi.kmp.engine.input.SpecSource
import com.asyncapi.kmp.engine.input.Specification
import com.asyncapi.kmp.engine.config.NO_CONTEXTS_SAVED
import com.asyncapi.kmp.engine.errors.ApplicationError
import com.asyncapi.kmp.engine.errors.CliErrorCode
import com.asyncapi.kmp.cli.testing.TestWorld
import com.asyncapi.kmp.cli.testing.golden
import com.asyncapi.kmp.cli.testing.withWorld
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class InputServiceTest {
    private val doc = "asyncapi: 3.0.0\ninfo:\n  title: T\n  version: 1.0.0\n"

    private suspend fun TestWorld.load(input: String?, proxy: ProxySettings = ProxySettings.NONE) =
        services.input.load(input, proxy)

    private suspend fun TestWorld.loadFails(input: String?, code: CliErrorCode): ApplicationError {
        val e = assertFailsWith<ApplicationError> { load(input) }
        assertEquals(code, e.code, e.message)
        return e
    }

    private fun TestWorld.contexts(json: String) {
        fs.writeText(fs.resolve(home, ".asyncapi-cli"), json)
    }

    private fun Specification.filePath() = assertIs<SpecSource.File>(source).path

    // --- 0. stdin ---

    @Test
    fun `dash reads stdin`() = runTest {
        withWorld {
            env.stdin = doc
            write("-", "not this one")
            val spec = load("-")
            assertEquals(doc, spec.text)
            assertEquals(SpecSource.Stdin, spec.source)
            assertTrue(spec.baseUri.startsWith("file:///") && spec.baseUri.endsWith("/work/-"), spec.baseUri)
        }
    }

    // --- 1. file ---

    @Test
    fun `dot-prefixed path is a file`() = runTest {
        withWorld {
            write("specs/a.yml", doc)
            val spec = load("./specs/a.yml")
            assertEquals(doc, spec.text)
            assertEquals("./specs/a.yml", spec.filePath())
            assertTrue(spec.baseUri.startsWith("file:///") && spec.baseUri.endsWith("/work/specs/a.yml"), spec.baseUri)
        }
    }

    @Test
    fun `existing file wins over a context with the same name`() = runTest {
        withWorld {
            write("prod", doc)
            write("other.yml", "other")
            contexts("""{"store":{"prod":"other.yml"}}""")
            assertEquals(doc, load("prod").text)
        }
    }

    @Test
    fun `missing dot-prefixed file exits 30 like the validate missing-file golden`() = runTest {
        withWorld {
            write("asyncapi.yaml", doc) // QUIRK Q302 (fixed): no fallback for an explicit input
            val e = loadFails("./missing.yml", CliErrorCode.SPEC_FILE_NOT_FOUND)
            val g = golden("validate/missing-file.json")
            assertEquals(g.getValue("exitCode").jsonPrimitive.content.toInt(), e.exitCode)
            assertEquals(g.getValue("stderr").jsonPrimitive.content, "${e.displayName}: ${e.message}\n")
        }
    }

    @Test
    fun `dot-prefixed directory is not found`() = runTest {
        withWorld {
            fs.createDirectories(fs.resolve(cwd, "dir"))
            loadFails("./dir", CliErrorCode.SPEC_FILE_NOT_FOUND)
        }
    }

    // --- 2. URL ---

    @Test
    fun `http url is fetched with matching auth headers`() = runTest {
        withWorld {
            http.responses["https://example.com/api/asyncapi.yml"] = doc
            services.auth.add(com.asyncapi.kmp.engine.config.AuthEntry("https://example.com/api/*", "tok", headers = mapOf("X-Org" to "o")))
            val spec = load("https://example.com/api/asyncapi.yml")
            assertEquals(doc, spec.text)
            assertEquals("https://example.com/api/asyncapi.yml", spec.baseUri)
            val request = http.requests.single()
            assertEquals(mapOf("Authorization" to "Bearer tok", "X-Org" to "o"), request.headers)
        }
    }

    @Test
    fun `http error status exits 43`() = runTest {
        withWorld {
            write("asyncapi.yaml", doc)
            val e = loadFails("https://example.com/missing.yml", CliErrorCode.HTTP_RESPONSE_ERROR)
            assertEquals(43, e.exitCode)
            assertEquals("error loading AsyncAPI document from url", e.displayName)
            assertEquals("Failed to download https://example.com/missing.yml.", e.message)
            assertEquals(mapOf<String, Any?>("url" to "https://example.com/missing.yml", "status" to 404, "statusText" to "Not Found"), e.details)
        }
    }

    // --- 3. context name ---

    @Test
    fun `context name loads the context file`() = runTest {
        withWorld {
            write("specs/prod.yml", doc)
            contexts("""{"store":{"prod":"specs/prod.yml"}}""")
            val spec = load("prod")
            assertEquals(doc, spec.text)
            assertEquals("specs/prod.yml", spec.filePath())
        }
    }

    @Test
    fun `unknown context exits 55`() = runTest {
        withWorld {
            contexts("""{"store":{"prod":"specs/prod.yml"}}""")
            val e = loadFails("missing.yml", CliErrorCode.CONTEXT_NOT_FOUND)
            assertEquals("ContextError: Context \"missing.yml\" does not exist.", "${e.displayName}: ${e.message}")
            assertEquals(55, e.exitCode)
        }
    }

    @Test
    fun `name without context file exits 30 with the options message`() = runTest {
        withWorld {
            write("asyncapi.yaml", doc) // QUIRK Q302 (fixed)
            val e = loadFails("missing.yml", CliErrorCode.SPEC_FILE_NOT_FOUND)
            assertEquals("error locating AsyncAPI document", e.displayName)
            assertEquals(NO_CONTEXTS_SAVED, e.message)
        }
    }

    @Test
    fun `context pointing to a missing file exits 30`() = runTest {
        withWorld {
            contexts("""{"store":{"prod":"gone.yml"}}""")
            val e = loadFails("prod", CliErrorCode.SPEC_FILE_NOT_FOUND)
            assertEquals("gone.yml file does not exist.", e.message)
        }
    }

    @Test
    fun `context pointing to a directory exits 34`() = runTest {
        withWorld {
            fs.createDirectories(fs.resolve(cwd, "dir"))
            contexts("""{"store":{"prod":"dir"}}""")
            val e = loadFails("prod", CliErrorCode.FILE_READ_FAILED)
            assertEquals(34, e.exitCode)
            assertEquals("dir is a directory, not a file.", e.message)
        }
    }

    @Test
    fun `wrong context file format exits 54`() = runTest {
        withWorld {
            contexts("""{"store":{"prod":1}}""")
            assertEquals(54, loadFails("prod", CliErrorCode.CONTEXT_FILE_INVALID).exitCode)
        }
    }

    // --- 4. current context, 5. asyncapi.{json,yml,yaml} ---

    @Test
    fun `no input uses the current context before asyncapi files`() = runTest {
        withWorld {
            write("cur.yml", doc)
            write("asyncapi.yaml", "auto")
            contexts("""{"current":"c","store":{"c":"cur.yml"}}""")
            assertEquals(doc, load(null).text)
        }
    }

    @Test
    fun `no input without current context detects asyncapi json, yml, yaml in that order`() = runTest {
        withWorld {
            contexts("""{"store":{"c":"cur.yml"}}""")
            write("asyncapi.yaml", "yaml")
            assertEquals("asyncapi.yaml", load(null).filePath())
            write("asyncapi.yml", "yml")
            assertEquals("asyncapi.yml", load(null).filePath())
            write("asyncapi.json", "json")
            assertEquals("json", load(null).text)
        }
    }

    @Test
    fun `no input without context file detects asyncapi files`() = runTest {
        withWorld {
            write("asyncapi.yml", doc)
            assertEquals(doc, load(null).text)
        }
    }

    @Test
    fun `no input with unknown current context and no asyncapi file exits 55`() = runTest {
        withWorld {
            contexts("""{"current":"x","store":{"c":"cur.yml"}}""")
            loadFails(null, CliErrorCode.CONTEXT_NOT_FOUND)
        }
    }

    @Test
    fun `no input without current context and no asyncapi file exits 56`() = runTest {
        withWorld {
            contexts("""{"store":{"c":"cur.yml"}}""")
            assertEquals(56, loadFails(null, CliErrorCode.CURRENT_CONTEXT_NOT_SET).exitCode)
        }
    }

    @Test
    fun `no input at all exits 30 with the options message`() = runTest {
        withWorld {
            val e = loadFails(null, CliErrorCode.SPEC_FILE_NOT_FOUND)
            assertEquals(NO_CONTEXTS_SAVED, e.message)
            assertEquals(30, e.exitCode)
        }
    }

    // --- every fetch: auth + proxy on main document and remote refs (D30) ---

    private val withRef = """
        asyncapi: 3.0.0
        info:
          title: T
          version: 1.0.0
        components:
          schemas:
            A:
              ${'$'}ref: 'https://schemas.example.com/a.json'
    """.trimIndent()

    @Test
    fun `auth and proxy apply to the main document and remote refs`() = runTest {
        withWorld {
            http.responses["https://example.com/asyncapi.yml"] = withRef
            http.responses["https://schemas.example.com/a.json"] = """{"type":"string"}"""
            services.auth.add(com.asyncapi.kmp.engine.config.AuthEntry("https://**", "tok", authType = "Token"))
            env.variables["HTTPS_PROXY"] = "http://proxy.local:3128"
            val proxy = ProxySettings.resolve(null, null, env)

            val spec = load("https://example.com/asyncapi.yml", proxy)
            services.input.parser(spec, proxy).parse().dereference()

            assertEquals(listOf("https://example.com/asyncapi.yml", "https://schemas.example.com/a.json"), http.requests.map { it.url })
            http.requests.forEach { assertEquals(mapOf("Authorization" to "Token tok"), it.headers) }
            http.requests.forEach {
                val choice = assertNotNull(it.proxy)
                assertEquals("proxy.local", choice.host)
                assertEquals(3128, choice.port)
                assertEquals(ProxySource.ENV, choice.source)
            }
        }
    }

    @Test
    fun `remote refs of a local file use the run's loaders`() = runTest {
        withWorld {
            write("asyncapi.yaml", withRef)
            http.responses["https://schemas.example.com/a.json"] = """{"type":"string"}"""
            env.variables["NO_PROXY"] = ".example.com"
            env.variables["HTTPS_PROXY"] = "proxy.local:3128"
            val proxy = ProxySettings.resolve(null, null, env)

            val spec = load(null, proxy)
            services.input.parser(spec, proxy).parse().dereference()

            assertEquals(listOf("https://schemas.example.com/a.json"), http.requests.map { it.url })
            assertTrue(http.requests.all { it.proxy == null }, "NO_PROXY bypass")
        }
    }

    @Test
    fun `a proxy refusal keeps its error code`() = runTest {
        withWorld {
            val refusing = com.asyncapi.kmp.engine.CliServices(env, fs, { _, proxy ->
                if (proxy != null) throw ApplicationError(CliErrorCode.PROXY_ERROR, "no proxy here")
                http.create(emptyList(), null)
            })
            val e = assertFailsWith<ApplicationError> {
                refusing.input.load("https://example.com/a.yml", ProxySettings.resolve("h", "1", env))
            }
            assertEquals(CliErrorCode.PROXY_ERROR, e.code)
            assertEquals(42, e.exitCode)
            assertTrue(http.requests.isEmpty())
        }
    }

    @Test
    fun `broken auth config fails only when fetching`() = runTest {
        withWorld {
            write("asyncapi.yaml", doc)
            fs.createDirectories(fs.resolve(home, ".asyncapi"))
            fs.writeText(fs.resolve(home, ".asyncapi/config.json"), "{")
            assertEquals(doc, load(null).text)
            val e = loadFails("https://example.com/a.yml", CliErrorCode.CONFIG_FILE_INVALID)
            assertEquals(54, e.exitCode)
        }
    }
}
