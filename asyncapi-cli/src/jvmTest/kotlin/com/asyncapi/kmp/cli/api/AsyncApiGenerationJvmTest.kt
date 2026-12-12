package com.asyncapi.kmp.engine.api

import java.io.File
import java.net.URLClassLoader
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking

/** `classpath:` / `jar:` template sets and inputs (JVM), through the public [AsyncApiGeneration] facade. */
class AsyncApiGenerationJvmTest {
    private val document = """
        asyncapi: 3.0.0
        info: { title: Users, version: 1.0.0 }
        channels:
          users:
            messages:
              User:
                payload:
                  ${'$'}ref: './schemas/user.yml'
        operations:
          onUser:
            action: receive
            channel: { ${'$'}ref: '#/channels/users' }
    """.trimIndent()
    private val files = linkedMapOf(
        "apis/asyncapi.yml" to document,
        "apis/schemas/user.yml" to "type: object\nproperties:\n  name: { type: string }\n",
        "sets/demo/asyncapi-template.yaml" to
            "name: demo\noptions:\n  greeting: {type: string, default: hi}\ntemplates:\n  - {slot: common, template: templates/readme.md.hbs, target: docs/README.md}\n",
        "sets/demo/templates/readme.md.hbs" to "{{> title}}|{{asyncapi.channels.users.messages.User.payload.type}}\n",
        "sets/demo/partials/title.hbs" to "{{greeting}} {{asyncapi.info.title}}",
    )

    private val tmp: File = Files.createTempDirectory("asyncapi-gen").toFile().apply { deleteOnExit() }

    private fun archive(name: String): File {
        val file = File(tmp, name)
        ZipOutputStream(file.outputStream()).use { zip ->
            for ((path, text) in files) {
                zip.putNextEntry(ZipEntry(path))
                zip.write(text.toByteArray())
            }
        }
        return file
    }

    private inline fun <T> withClassPath(entry: File, block: () -> T): T {
        val thread = Thread.currentThread()
        val previous = thread.contextClassLoader
        return URLClassLoader(arrayOf(entry.toURI().toURL()), null).use { loader ->
            thread.contextClassLoader = loader
            try {
                block()
            } finally {
                thread.contextClassLoader = previous
            }
        }
    }

    @Test
    fun `classpath template set and input from a jar`(): Unit = runBlocking {
        val jar = archive("sets.jar")
        val report = withClassPath(jar) {
            AsyncApiGeneration(tmp.path).fromTemplate(
                TemplateRequest("classpath:apis/asyncapi.yml", "classpath:sets/demo", "out1", mapOf("greeting" to "hello")),
            )
        }
        assertEquals("hello Users|object\n", File(tmp, "out1/docs/README.md").readText())
        assertEquals(listOf(File(tmp, "out1/docs/README.md").path), report.files.map { File(it).path })
    }

    @Test
    fun `classpath template set from a class path directory`() = runBlocking<Unit> {
        val dir = File(tmp, "classes").apply { mkdirs() }
        for ((path, text) in files) File(dir, path).apply { parentFile.mkdirs() }.writeText(text)
        withClassPath(dir) {
            AsyncApiGeneration(tmp.path).fromTemplate(TemplateRequest("classpath:apis/asyncapi.yml", "classpath:/sets/demo/", "out2"))
        }
        assertEquals("hi Users|object\n", File(tmp, "out2/docs/README.md").readText())
    }

    @Test
    fun `relative jar file URIs resolve against the working directory`() = runBlocking<Unit> {
        archive("bundle.zip")
        AsyncApiGeneration(tmp.path).fromTemplate(
            TemplateRequest("jar:file:bundle.zip!/apis/asyncapi.yml", "jar:file:bundle.zip!/sets/demo", "out3"),
        )
        assertEquals("hi Users|object\n", File(tmp, "out3/docs/README.md").readText())
    }

    @Test
    fun `models from a jar input`() = runBlocking<Unit> {
        val zip = archive("models.zip")
        val report = AsyncApiGeneration(tmp.path).models(
            ModelsRequest("jar:${zip.toURI()}!/apis/asyncapi.yml", "java", "models", packageName = "com.example"),
        )
        assertTrue(report.models.isNotEmpty())
        assertTrue(report.files.any { it.endsWith(".java") })
    }

    @Test
    fun `missing classpath set and input fail with CLI codes`() = runBlocking<Unit> {
        val notFound = assertFailsWith<GenerationException> {
            AsyncApiGeneration(tmp.path).fromTemplate(TemplateRequest("classpath:apis/asyncapi.yml", "classpath:nope", "out4"))
        }
        assertEquals("TEMPLATE_NOT_FOUND", notFound.code)
        val missingInput = assertFailsWith<GenerationException> {
            AsyncApiGeneration(tmp.path).models(ModelsRequest("classpath:nope.yml", "java", "out5", packageName = "x"))
        }
        assertEquals("SPEC_FILE_NOT_FOUND", missingInput.code)
    }
}
