package com.asyncapi.kmp.parser

import java.io.File
import java.net.URLClassLoader
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.runBlocking

class ArchiveDocumentLoaderTest {
    private val document = """
        asyncapi: 3.0.0
        info: { title: t, version: 1.0.0 }
        channels:
          users:
            messages:
              User:
                payload:
                  ${'$'}ref: './schemas/user.yml'
    """.trimIndent()
    private val schema = "type: object\nproperties:\n  name: { type: string }\n"

    private fun archive(prefix: String): File {
        val file = Files.createTempFile("apis", ".zip").toFile().apply { deleteOnExit() }
        ZipOutputStream(file.outputStream()).use { zip ->
            zip.putNextEntry(ZipEntry("${prefix}asyncapi.yml")); zip.write(document.toByteArray())
            zip.putNextEntry(ZipEntry("${prefix}schemas/user.yml")); zip.write(schema.toByteArray())
        }
        return file
    }

    private fun payloadType(parser: AsyncApiParser): Any? = runBlocking {
        val root = parser.dereference().getDocument().effectiveRoot as Map<*, *>
        val message = ((root["channels"] as Map<*, *>)["users"] as Map<*, *>).let { (it["messages"] as Map<*, *>)["User"] as Map<*, *> }
        (message["payload"] as Map<*, *>)["type"]
    }

    @Test
    fun `jar URI input resolves relative refs inside the archive`() {
        val zip = archive("")
        assertEquals("object", payloadType(AsyncApiParser("jar:${zip.toURI()}!/asyncapi.yml")))
    }

    @Test
    fun `classpath URI input resolves relative refs on the classpath`() {
        val jar = archive("apis/")
        val thread = Thread.currentThread()
        val previous = thread.contextClassLoader
        URLClassLoader(arrayOf(jar.toURI().toURL()), null).use { loader ->
            thread.contextClassLoader = loader
            try {
                assertEquals("object", payloadType(AsyncApiParser("classpath:apis/asyncapi.yml")))
            } finally {
                thread.contextClassLoader = previous
            }
        }
    }

    @Test
    fun `split jar URI`() {
        assertEquals("file:/a/b.zip" to "x/y.yml", ArchiveDocumentLoader.splitJarUri("jar:file:/a/b.zip!/x/./z/../y.yml"))
    }
}
