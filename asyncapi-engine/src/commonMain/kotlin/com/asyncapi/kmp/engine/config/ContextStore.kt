package com.asyncapi.kmp.engine.config

import com.asyncapi.kmp.engine.InternalEngineApi
import com.asyncapi.kmp.engine.errors.ApplicationError
import com.asyncapi.kmp.engine.errors.CliErrorCode
import com.asyncapi.kmp.engine.io.CliEnvironment
import com.asyncapi.kmp.engine.io.FileSystem
import com.asyncapi.kmp.engine.io.FileSystemException
import com.asyncapi.kmp.engine.output.JsonText
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** Upstream `NO_CONTEXTS_SAVED`: how the CLI finds the AsyncAPI document. */
@InternalEngineApi
public const val NO_CONTEXTS_SAVED = """These are your options to specify in the CLI what AsyncAPI file should be used:
	- You can provide a path to the AsyncAPI file: asyncapi <command> path/to/file/asyncapi.yml
	- You can provide URL to the AsyncAPI file: asyncapi <command> https://example.com/path/to/file/asyncapi.yml
	- You can also pass a saved context that points to your AsyncAPI file: asyncapi <command> context-name
	- In case you did not specify a context that you want to use, the CLI checks if there is a default context and uses it. To set default context run: asyncapi config context use mycontext
	- In case you did not provide any reference to AsyncAPI file and there is no default context, the CLI detects if in your current working directory you have files like asyncapi.json, asyncapi.yml, asyncapi.yaml. Just rename your file accordingly.
"""

/**
 * Context file content `{"current"?: name, "store": {name: path}}`. [keyCount] = top-level keys as read
 * (upstream "empty" = only `store`, and it is empty).
 */
@InternalEngineApi
public class ContextFile(
    var current: String?,
    val store: LinkedHashMap<String, String>,
    private val keyCount: Int = if (current == null) 1 else 2,
) {
    val isEmpty: Boolean get() = keyCount == 1 && store.isEmpty()
}

/** A context as shown by `config context current`. */
@InternalEngineApi
public class CurrentContext(val current: String, val context: String)

/**
 * Context store, same file and format as upstream (D30): `.asyncapi-cli` (or `$CUSTOM_CONTEXT_FILENAME`) found in
 * cwd, its parents up to the git repository root, then home; else `$CUSTOM_CONTEXT_FILE_LOCATION` or home.
 * Written as compact JSON `{"current":...,"store":{...}}`. Errors = upstream context errors with their codes.
 *
 * Upstream: src/domains/models/Context.ts, src/errors/context-error.ts
 */
@InternalEngineApi
public class ContextStore(private val fs: FileSystem, private val env: CliEnvironment) {
    private val fileName: String = env.variable("CUSTOM_CONTEXT_FILENAME")?.takeIf { it.isNotEmpty() } ?: DEFAULT_FILENAME

    /** Directory with `.git` at or above cwd, else cwd (upstream `getRepoRootPath`). */
    val repoRoot: String by lazy {
        generateSequence(env.cwd) { fs.parent(it) }.firstOrNull { fs.isDirectory(fs.resolve(it, ".git")) } ?: env.cwd
    }

    /** The context file in use (upstream `CONTEXT_FILE_PATH` after `getContextFilePath()`). */
    val path: String by lazy {
        val dirs = generateSequence(env.cwd) { dir -> if (dir == repoRoot) null else fs.parent(dir) } + env.home
        dirs.map { fs.resolve(it, fileName) }.firstOrNull { readValid(it) != null }
            ?: fs.resolve(env.variable("CUSTOM_CONTEXT_FILE_LOCATION")?.takeIf { it.isNotEmpty() } ?: env.home, fileName)
    }

    /** Upstream `loadContextFile`: missing/unreadable → CONTEXT_FILE_NOT_FOUND, bad JSON/shape → CONTEXT_FILE_INVALID. */
    fun load(): ContextFile {
        val text = try {
            fs.readText(path)
        } catch (e: FileSystemException) {
            throw contextError(CliErrorCode.CONTEXT_FILE_NOT_FOUND, NO_CONTEXTS_SAVED, e)
        }
        return parse(text) ?: throw contextError(CliErrorCode.CONTEXT_FILE_INVALID, wrongFormat(path))
    }

    /** Path of the context [name], or of the current context when [name] is null (upstream `loadContext`). */
    fun contextPath(name: String? = null): String {
        val file = load()
        val key = name ?: file.current ?: throw contextError(
            CliErrorCode.CURRENT_CONTEXT_NOT_SET, "No context is set as current, please set a current context.",
        )
        return file.store[key] ?: throw notFound(key)
    }

    /** Upstream `initContext`: `.` = cwd, `./` = repo root, `~`/home = home, anything else = cwd. Returns the path. */
    fun init(target: String?): String {
        val dir = when (target) {
            "./" -> repoRoot
            "~", env.home -> env.home
            else -> env.cwd
        }
        val file = fs.resolve(dir, fileName)
        write(file, JsonText.stringify(linkedMapOf("store" to linkedMapOf<String, String>())))
        return file
    }

    fun add(name: String, specPath: String) {
        val file = load()
        if (name in file.store) {
            throw contextError(
                CliErrorCode.CONTEXT_ALREADY_EXISTS,
                "Context with name \"$name\" already exists in context file \"$path\".",
            )
        }
        file.store[name] = specPath
        save(file)
    }

    fun remove(name: String) {
        val file = loadNonEmpty()
        if (name !in file.store) throw notFound(name)
        if (file.current == name) file.current = null
        file.store.remove(name)
        save(file)
    }

    fun current(): CurrentContext {
        val file = loadNonEmpty()
        val context = contextPath()
        return CurrentContext(file.current!!, context)
    }

    fun use(name: String) {
        val file = loadNonEmpty()
        if (name !in file.store) throw notFound(name)
        file.current = name
        save(file)
    }

    fun edit(name: String, specPath: String) {
        val file = loadNonEmpty()
        file.store[name] = specPath
        save(file)
    }

    private fun loadNonEmpty(): ContextFile = load().also {
        if (it.isEmpty) throw contextError(CliErrorCode.CONTEXT_FILE_EMPTY, "Context file \"$path\" is empty.")
    }

    private fun save(file: ContextFile) {
        val content = linkedMapOf<String, Any?>()
        file.current?.let { content["current"] = it }
        content["store"] = file.store
        write(path, JsonText.stringify(content))
    }

    private fun write(file: String, text: String) {
        try {
            fs.writeText(file, text)
        } catch (e: FileSystemException) {
            throw contextError(CliErrorCode.CONFIG_WRITE_FAILED, "Error writing context file \"$file\".", e)
        }
    }

    private fun readValid(file: String): ContextFile? =
        try {
            parse(fs.readText(file))
        } catch (_: FileSystemException) {
            null
        }

    private fun notFound(name: String) = contextError(CliErrorCode.CONTEXT_NOT_FOUND, "Context \"$name\" does not exist.")

    companion object {
        const val DEFAULT_FILENAME = ".asyncapi-cli"

        /** Upstream `isContextFileValid`: 1–2 top-level keys, `store` = object of strings. */
        fun parse(text: String): ContextFile? {
            val obj = try {
                Json.parseToJsonElement(text) as? JsonObject
            } catch (_: IllegalArgumentException) {
                null
            } ?: return null
            if (obj.size !in 1..2) return null
            val store = obj["store"] as? JsonObject ?: return null
            val entries = LinkedHashMap<String, String>()
            for ((k, v) in store) {
                if (v !is JsonPrimitive || !v.isString) return null
                entries[k] = v.content
            }
            val current = (obj["current"] as? JsonPrimitive)?.takeIf { it.isString }?.content
            return ContextFile(current, entries, obj.size)
        }

        fun wrongFormat(path: String) =
            "Context file \"$path\" has wrong format. Make sure your context file follows the structure described in section \"Context File structure\" at https://www.asyncapi.com/docs/tools/cli/context#context-file-structure"

        fun contextError(code: CliErrorCode, message: String, cause: Throwable? = null) =
            ApplicationError(code, message, displayName = "ContextError", cause = cause)
    }
}
