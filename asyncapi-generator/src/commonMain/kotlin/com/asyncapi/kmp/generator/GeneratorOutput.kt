package com.asyncapi.kmp.generator

import com.asyncapi.kmp.generator.loader.TemplateFileSystem
import com.asyncapi.kmp.generator.loader.platformTemplateFileSystem
import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic

/**
 * Where [TemplateGenerator] writes. The only way generated files reach a file system: the engine itself does no I/O.
 * Paths are relative to the output root, `/`-separated. Implementations: [directory] (real or injected
 * [TemplateFileSystem]) and [MemoryOutput] (tests, previews).
 */
public abstract class GeneratorOutput internal constructor() {
    /** `true` when [path] already exists in the output. */
    internal abstract fun exists(path: String): Boolean

    internal abstract fun write(path: String, content: ByteArray)

    /**
     * `null` when the output may be written without `--force-write`, else why not (upstream generator
     * `verifyTargetDir`: non-empty directory).
     */
    internal abstract fun checkTarget(): String?

    public companion object {
        /** Output directory [path] (created on first write) through [fs]. */
        @JvmStatic
        @JvmOverloads
        public fun directory(path: String, fs: TemplateFileSystem = platformTemplateFileSystem()): GeneratorOutput =
            DirectoryOutput(path.trimEnd('/', '\\'), fs)
    }
}

/** In-memory output: [files] after a run. [initial] = files already present (e.g. a previous run). */
public class MemoryOutput @JvmOverloads constructor(initial: Map<String, ByteArray> = emptyMap()) : GeneratorOutput() {
    private val contents = LinkedHashMap<String, ByteArray>().apply { for ((k, v) in initial) put(k, v.copyOf()) }

    /** Every file, sorted by path. */
    public val files: Map<String, ByteArray> get() = contents.keys.sorted().associateWith { contents.getValue(it).copyOf() }

    /** File as UTF-8 text, `null` if absent. */
    public fun readText(path: String): String? = contents[path]?.decodeToString()

    override fun exists(path: String): Boolean = path in contents

    override fun write(path: String, content: ByteArray) {
        contents[path] = content.copyOf()
    }

    override fun checkTarget(): String? = if (contents.isEmpty()) null else "output is not empty"
}

private class DirectoryOutput(private val dir: String, private val fs: TemplateFileSystem) : GeneratorOutput() {
    override fun exists(path: String): Boolean = fs.exists("$dir/$path")

    override fun write(path: String, content: ByteArray) = fs.writeBytes("$dir/$path", content)

    override fun checkTarget(): String? =
        if (fs.exists(dir) && fs.isDirectory(dir) && fs.listFiles(dir).isNotEmpty()) {
            "\"$dir\" is not an empty directory. You might override your work. Use --force-write to skip this rule."
        } else {
            null
        }

    override fun toString(): String = "GeneratorOutput($dir)"
}
