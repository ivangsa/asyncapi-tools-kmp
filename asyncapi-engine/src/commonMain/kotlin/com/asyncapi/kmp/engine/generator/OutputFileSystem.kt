package com.asyncapi.kmp.engine.generator

import com.asyncapi.kmp.engine.InternalEngineApi
import com.asyncapi.kmp.engine.errors.ApplicationError
import com.asyncapi.kmp.engine.errors.CliErrorCode
import com.asyncapi.kmp.engine.errors.CliSignal
import com.asyncapi.kmp.engine.io.FileFailure
import com.asyncapi.kmp.engine.io.FileSystem
import com.asyncapi.kmp.engine.io.FileSystemException
import com.asyncapi.kmp.generator.loader.TemplateFileSystem

/**
 * [TemplateFileSystem] for [com.asyncapi.kmp.generator.GeneratorOutput.directory]: writes go through the CLI
 * [FileSystem], so a failed write keeps its cause. Permission denied → `FILE_PERMISSION_DENIED` (31), anything else →
 * `FILE_WRITE_FAILED` (35), as `generate models` does. They leave the generator as [CliSignal].
 */
@InternalEngineApi
public class OutputFileSystem(private val fs: FileSystem, private val reads: TemplateFileSystem) : TemplateFileSystem {
    override val home: String get() = reads.home

    override fun exists(path: String): Boolean = fs.isFile(path) || fs.isDirectory(path)

    override fun isDirectory(path: String): Boolean = fs.isDirectory(path)

    override fun readBytes(path: String): ByteArray = reads.readBytes(path)

    override fun listFiles(dir: String): List<String> = reads.listFiles(dir)

    override fun writeBytes(path: String, bytes: ByteArray) {
        try {
            fs.parent(path)?.let { fs.createDirectories(it) }
            fs.writeBytes(path, bytes)
        } catch (e: FileSystemException) {
            val code = if (e.failure == FileFailure.PERMISSION_DENIED) CliErrorCode.FILE_PERMISSION_DENIED else CliErrorCode.FILE_WRITE_FAILED
            throw CliSignal(ApplicationError(code, "Could not write $path: ${e.message}", linkedMapOf("path" to path), cause = e))
        }
    }

    override fun deleteRecursively(path: String): Unit = reads.deleteRecursively(path)
}
