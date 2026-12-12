package com.asyncapi.kmp.cli.config

import com.asyncapi.kmp.engine.config.AuthEntry
import com.asyncapi.kmp.engine.config.AuthStore
import com.asyncapi.kmp.engine.errors.ApplicationError
import com.asyncapi.kmp.engine.errors.CliErrorCode
import com.asyncapi.kmp.cli.testing.TestWorld
import com.asyncapi.kmp.cli.testing.withWorld
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AuthStoreTest {
    private val TestWorld.configFile get() = fs.resolve(fs.resolve(home, ".asyncapi"), "config.json")

    private fun TestWorld.writeConfig(text: String) {
        fs.createDirectories(fs.resolve(home, ".asyncapi"))
        fs.writeText(configFile, text)
    }

    @Test
    fun `wildcard patterns match URL prefixes`() {
        fun m(pattern: String, url: String) = AuthEntry(pattern, "t").matches(url)
        assertTrue(m("https://api.example.com", "https://api.example.com/a/b.yml")) // prefix
        assertFalse(m("https://api.example.com", "http://api.example.com/a"))
        assertTrue(m("https://*.example.com/", "https://api.example.com/x"))
        assertFalse(m("https://*.example.com/", "https://a/b.example.com/x"))
        assertTrue(m("https://example.com/*/schemas", "https://example.com/v1/schemas/a.json"))
        assertFalse(m("https://example.com/*/schemas", "https://example.com/v1/v2/schemas/a.json"))
        // QUIRK Q301 (fixed): `**` crosses segments (upstream: one segment only)
        assertTrue(m("https://example.com/**/schemas", "https://example.com/v1/v2/schemas/a.json"))
        // regex characters are literal
        assertFalse(m("https://example.com/a.b", "https://example.com/aXb"))
        assertTrue(m("https://example.com/(x)+[y]?", "https://example.com/(x)+[y]?/z"))
    }

    @Test
    fun `first matching entry wins and builds the Authorization header`() = withWorld {
        writeConfig(
            """{"auth":[{"pattern":"https://a.com/private","token":"p","authType":"token","headers":{"X-A":"1"}},""" +
                """{"pattern":"https://a.com","token":"t"}]}""",
        )
        val store = AuthStore(fs, env)
        assertEquals(mapOf("Authorization" to "token p", "X-A" to "1"), store.forUrl("https://a.com/private/x")!!.requestHeaders { null })
        assertEquals(mapOf("Authorization" to "Bearer t"), store.forUrl("https://a.com/public")!!.requestHeaders { null })
        assertNull(store.forUrl("https://b.com/"))

        val values = store.authenticationValues()
        fun headers(url: String) = values.filter { it.matches(url) }.associate { it.key to it.value }
        assertEquals(mapOf("Authorization" to "token p", "X-A" to "1"), headers("https://a.com/private/x"))
        assertEquals(mapOf("Authorization" to "Bearer t"), headers("https://a.com/public"))
        assertEquals(emptyMap(), headers("https://b.com/"))
    }

    @Test
    fun `custom headers override Authorization`() {
        val e = AuthEntry("x", "t", headers = mapOf("Authorization" to "Basic abc"))
        assertEquals(mapOf("Authorization" to "Basic abc"), e.requestHeaders { null })
    }

    @Test
    fun `add writes the upstream format and keeps other keys`(): Unit = withWorld {
        val store = AuthStore(fs, env)
        assertTrue(store.entries().isEmpty())
        store.add(AuthEntry("https://a.com/*", "t", "Bearer"))
        assertEquals(
            "{\n  \"auth\": [\n    {\n      \"pattern\": \"https://a.com/*\",\n      \"token\": \"t\",\n      \"authType\": \"Bearer\"\n    }\n  ]\n}",
            read(configFile),
        )
        writeConfig("""{"other":{"n":1.5,"b":true,"z":null},"auth":[]}""")
        store.add(AuthEntry("p", "t", "Token", mapOf("H" to "v")))
        assertEquals(
            """{"other":{"n":1.5,"b":true,"z":null},"auth":[{"pattern":"p","token":"t","authType":"Token","headers":{"H":"v"}}]}""",
            read(configFile).replace(Regex("""\s"""), ""),
        )
        assertEquals(listOf("p"), store.entries().map { it.pattern })
    }

    @Test
    fun `invalid config exits 54`(): Unit = withWorld {
        writeConfig("{not json")
        val e = assertFailsWith<ApplicationError> { AuthStore(fs, env).entries() }
        assertEquals(CliErrorCode.CONFIG_FILE_INVALID, e.code)
        assertEquals(54, e.exitCode)
        assertEquals(mapOf<String, Any?>("path" to configFile), e.details)
    }

    @Test
    fun `unreadable config exits 57`(): Unit = withWorld {
        fs.createDirectories(configFile) // a directory where the file should be
        val e = assertFailsWith<ApplicationError> { AuthStore(fs, env).entries() }
        assertEquals(CliErrorCode.CONFIG_READ_FAILED, e.code)
        assertEquals(57, e.exitCode)
    }
}
