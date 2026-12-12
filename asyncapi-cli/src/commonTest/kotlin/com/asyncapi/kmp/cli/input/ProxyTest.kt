package com.asyncapi.kmp.cli.input

import com.asyncapi.kmp.engine.input.ProxySettings
import com.asyncapi.kmp.engine.input.ProxySource
import com.asyncapi.kmp.cli.CliIo
import com.asyncapi.kmp.cli.commands.AsyncApiCommand
import com.asyncapi.kmp.engine.errors.ApplicationError
import com.asyncapi.kmp.engine.errors.CliErrorCode
import com.asyncapi.kmp.cli.output.StructuredOutput
import com.asyncapi.kmp.cli.testing.FakeEnvironment
import com.asyncapi.kmp.cli.testing.cli
import com.github.ajalt.clikt.parameters.groups.provideDelegate
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ProxyTest {
    private fun settings(vararg env: Pair<String, String>, host: String? = null, port: String? = null) =
        ProxySettings.resolve(host, port, FakeEnvironment("/", "/", env.toMap().toMutableMap()))

    @Test
    fun `env proxy per scheme`() {
        val s = settings("HTTPS_PROXY" to "http://secure:8443", "http_proxy" to "plain:8080")
        assertEquals("secure", s.proxyFor("https://example.com/a")!!.host)
        assertEquals(8443, s.proxyFor("https://example.com/a")!!.port)
        val plain = s.proxyFor("http://example.com/a")!!
        assertEquals("plain" to 8080, plain.host to plain.port)
        assertEquals(ProxySource.ENV, plain.source)
        assertNull(s.proxyFor("file:///a.yml"))
        assertNull(settings().proxyFor("https://example.com"))
    }

    @Test
    fun `flags win over env for every scheme`() {
        val s = settings("HTTPS_PROXY" to "http://secure:8443", host = "flag", port = "3128")
        for (url in listOf("https://example.com", "http://example.com")) {
            val c = s.proxyFor(url)!!
            assertEquals("flag" to 3128, c.host to c.port)
            assertEquals(ProxySource.FLAGS, c.source)
            assertEquals("http://flag:3128", c.url)
        }
    }

    @Test
    fun `NO_PROXY matching`() {
        val s = settings(
            "HTTPS_PROXY" to "p:1",
            "NO_PROXY" to "localhost, .internal.net,*.corp.com example.org:8443,[::1],10.0.0.1",
        )
        fun direct(url: String) = s.proxyFor(url) == null
        assertTrue(direct("https://localhost/a"))
        assertTrue(direct("https://LOCALHOST:9000/a"))
        assertTrue(direct("https://a.internal.net/x"))
        assertTrue(direct("https://internal.net/x"))
        assertTrue(direct("https://b.corp.com/"))
        assertTrue(direct("https://corp.com/"))
        assertTrue(direct("https://example.org:8443/"))
        assertTrue(direct("https://sub.example.org:8443/"))
        assertTrue(direct("https://[::1]/"))
        assertTrue(direct("https://10.0.0.1/"))
        assertTrue(!direct("https://example.org/"), "port mismatch")
        assertTrue(!direct("https://notlocalhost/"))
        assertTrue(!direct("https://xinternal.net/"))
        assertTrue(!direct("https://10.0.0.10/"))
        assertTrue(settings("HTTPS_PROXY" to "p:1", "no_proxy" to "*").proxyFor("https://any.where/") == null)
        assertTrue(settings("NO_PROXY" to "example.com", host = "h", port = "1").proxyFor("https://example.com/") == null)
    }

    @Test
    fun `invalid proxy URL exits 42`() {
        val e = assertFailsWith<ApplicationError> { settings("HTTPS_PROXY" to "http://:x").proxyFor("https://a.com") }
        assertEquals(CliErrorCode.PROXY_CONFIGURATION_INVALID, e.code)
        assertEquals(42, e.exitCode)
    }

    private class ProxyCommand(io: CliIo) : AsyncApiCommand("asyncapi", "test", io) {
        val proxy by ProxyOptions()
        override suspend fun execute(): StructuredOutput? {
            io.out("${proxy.proxyHost}:${proxy.proxyPort}")
            return null
        }
    }

    @Test
    fun `proxy flags are a reusable option group`() = runTest {
        val r = cli("--proxyHost", "h", "--proxyPort", "8080", root = ::ProxyCommand)
        assertEquals(0, r.exitCode, r.stderr)
        assertEquals("h:8080", r.stdout)
        assertEquals("null:null", cli(root = ::ProxyCommand).stdout)
    }

    @Test
    fun `proxyHost without proxyPort exits 42`() = runTest {
        for ((args, message) in listOf(
            listOf("--proxyHost", "h") to "All of the following must be provided when using --proxyHost: --proxyPort",
            listOf("--proxyPort", "1") to "All of the following must be provided when using --proxyPort: --proxyHost",
            listOf("--proxyHost", "h", "--proxyPort", "x") to "Invalid --proxyPort: x (expected 1-65535)",
        )) {
            val r = cli(*args.toTypedArray(), root = ::ProxyCommand)
            assertEquals(42, r.exitCode)
            assertEquals("Error: $message\n", r.stderr)
            val j = cli(*(args + "--json").toTypedArray(), root = ::ProxyCommand)
            assertEquals(42, j.exitCode)
            assertTrue("PROXY_CONFIGURATION_INVALID" in j.stdout, j.stdout)
        }
    }
}
