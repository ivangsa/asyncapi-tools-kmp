package com.asyncapi.kmp.engine.config

import com.asyncapi.kmp.engine.InternalEngineApi
import com.asyncapi.kmp.engine.errors.ApplicationError
import com.asyncapi.kmp.engine.errors.CliErrorCode
import com.asyncapi.kmp.engine.io.CliEnvironment
import com.asyncapi.kmp.engine.io.FileFailure
import com.asyncapi.kmp.engine.io.FileSystem
import com.asyncapi.kmp.engine.io.FileSystemException
import com.asyncapi.kmp.engine.output.JsonText
import io.zenwave360.jsonrefparser.model.AuthenticationType
import io.zenwave360.jsonrefparser.model.AuthenticationValue
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull

/** An auth config entry: URL wildcard [pattern] → `Authorization: <authType> <token>` + extra [headers]. */
@InternalEngineApi
public class AuthEntry(
    val pattern: String,
    val token: String,
    val authType: String? = null,
    val headers: Map<String, String>? = null,
) {
    private val regex: Regex by lazy { wildcardToRegex(pattern) }

    /** Upstream `wildcardToRegex(pattern).test(url)`: prefix match, `**` = anything, `*` = anything but `/`. */
    fun matches(url: String): Boolean = regex.containsMatchIn(url)

    /** `$VAR` token: the name of the environment variable holding the token. */
    val tokenVariable: String? get() = tokenVariable(token)

    /**
     * Headers sent to a matching URL: `Authorization` first, custom headers merged over it. A `$VAR` token is
     * resolved with [variable]; unset → CONFIG_FILE_INVALID.
     */
    fun requestHeaders(variable: (String) -> String?): Map<String, String> {
        val name = tokenVariable
        // QUIRK Q303 (fixed): upstream stores `$VAR` as `VAR` and never resolves it; sent as the literal token.
        val value = if (name == null) token else variable(name)?.takeIf { it.isNotEmpty() } ?: throw ApplicationError(
            CliErrorCode.CONFIG_FILE_INVALID,
            "Auth config for \"$pattern\" uses environment variable \"$name\" as token, but it is not set.",
            details = linkedMapOf("pattern" to pattern, "variable" to name),
        )
        return linkedMapOf("Authorization" to "${authType ?: "Bearer"} $value") + headers.orEmpty()
    }

    fun toPlain(): Map<String, Any?> = linkedMapOf<String, Any?>("pattern" to pattern, "token" to token).also {
        if (authType != null) it["authType"] = authType
        if (headers != null) it["headers"] = headers
    }

    companion object {
        private val VARIABLE = Regex("^\\$([A-Za-z_][A-Za-z0-9_]*)$")

        /** Name of the environment variable when [token] is a `$VAR` reference, else null. */
        fun tokenVariable(token: String): String? = VARIABLE.find(token)?.groupValues?.get(1)

        // QUIRK Q301 (fixed): upstream rewrites `**` to `.*`, then every `*` (incl. that one) to `[^/]*`,
        // so `**` = `.[^/]*` (one path segment, at least one char).
        fun wildcardToRegex(pattern: String): Regex = Regex(
            "^" + pattern.split("**").joinToString(".*") { part ->
                part.split("*").joinToString("[^/]*") { if (it.isEmpty()) "" else Regex.escape(it) }
            },
        )
    }
}

/**
 * Auth config `~/.asyncapi/config.json` (`{"auth": [AuthEntry...]}`, other keys kept), same file and format as
 * upstream (D30); written with 2-space indent. The first entry matching a URL applies to every fetch of the
 * run, main document and remote `$ref`s, http and https (upstream: `$ref`s over https in `validate` only).
 *
 * Upstream: src/domains/services/config.service.ts
 */
@InternalEngineApi
public class AuthStore(private val fs: FileSystem, private val env: CliEnvironment) {
    val dir: String = fs.resolve(env.home, ".asyncapi")
    val path: String = fs.resolve(dir, "config.json")

    /** Entries in file order; no file → empty. Bad JSON → CONFIG_FILE_INVALID, unreadable → CONFIG_READ_FAILED. */
    fun entries(): List<AuthEntry> {
        val auth = loadConfig()["auth"] as? List<*> ?: return emptyList()
        return auth.mapNotNull { e ->
            val m = e as? Map<*, *> ?: return@mapNotNull null
            val pattern = m["pattern"] as? String ?: return@mapNotNull null
            val token = m["token"] as? String ?: return@mapNotNull null
            val headers = (m["headers"] as? Map<*, *>)?.entries
                ?.mapNotNull { (k, v) -> if (k is String && v is String) k to v else null }?.toMap()
            AuthEntry(pattern, token, m["authType"] as? String, headers)
        }
    }

    /** Upstream `getAuthForUrl`: first entry whose pattern matches [url]. */
    fun forUrl(url: String): AuthEntry? = entries().firstOrNull { it.matches(url) }

    /** Upstream `addAuthEntry`: appends to `auth`, keeps other keys. */
    fun add(entry: AuthEntry) {
        val config = loadConfig()
        @Suppress("UNCHECKED_CAST")
        val auth = (config["auth"] as? MutableList<Any?>) ?: mutableListOf<Any?>().also { config["auth"] = it }
        auth += entry.toPlain()
        try {
            fs.createDirectories(dir)
            fs.writeText(path, JsonText.stringify(config, "  "))
        } catch (e: FileSystemException) {
            throw ApplicationError(
                CliErrorCode.CONFIG_WRITE_FAILED, "Error writing config file: ${e.message}",
                details = linkedMapOf("path" to path), cause = e,
            )
        }
    }

    /**
     * JSRP auth values for the whole run: one header per (entry, header); each applies only to URLs whose
     * first matching entry is that entry (upstream first-match).
     */
    fun authenticationValues(): List<AuthenticationValue> {
        val entries = entries()
        if (entries.isEmpty()) return emptyList()
        return entries.flatMap { entry ->
            val first = { url: String -> entries.firstOrNull { it.matches(url) } === entry }
            val variable = entry.tokenVariable
            if (variable != null && env.variable(variable).isNullOrEmpty()) {
                // unset `$VAR` (Q303): fails only the fetches this entry applies to, with the auth/config error
                listOf(
                    AuthenticationValue(
                        key = "Authorization", value = "", type = AuthenticationType.HEADER,
                        urlMatcher = { url -> first(url).also { if (it) entry.requestHeaders(env::variable) } },
                    ),
                )
            } else {
                entry.requestHeaders(env::variable).map { (key, value) ->
                    AuthenticationValue(key = key, value = value, type = AuthenticationType.HEADER, urlMatcher = first)
                }
            }
        }
    }

    private fun loadConfig(): MutableMap<String, Any?> {
        val text = try {
            fs.readText(path)
        } catch (e: FileSystemException) {
            if (e.failure == FileFailure.NOT_FOUND) return linkedMapOf()
            throw ApplicationError(
                CliErrorCode.CONFIG_READ_FAILED, "Error reading config file: ${e.message}",
                details = linkedMapOf("path" to path), cause = e,
            )
        }
        val json = try {
            Json.parseToJsonElement(text)
        } catch (e: IllegalArgumentException) {
            throw ApplicationError(
                CliErrorCode.CONFIG_FILE_INVALID, "Error reading config file: ${e.message}",
                details = linkedMapOf("path" to path), cause = e,
            )
        }
        @Suppress("UNCHECKED_CAST")
        return (toPlain(json) as? MutableMap<String, Any?>) ?: linkedMapOf()
    }

    private fun toPlain(e: JsonElement): Any? = when (e) {
        is JsonNull -> null
        is JsonObject -> e.entries.associateTo(linkedMapOf<String, Any?>()) { (k, v) -> k to toPlain(v) }
        is JsonArray -> e.mapTo(mutableListOf()) { toPlain(it) }
        is JsonPrimitive -> if (e.isString) e.content else e.booleanOrNull ?: e.longOrNull ?: e.doubleOrNull
    }
}
