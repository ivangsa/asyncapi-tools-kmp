package com.asyncapi.kmp.cli.commands

import com.asyncapi.kmp.engine.listTree
import com.asyncapi.kmp.cli.testing.TestPaths
import com.asyncapi.kmp.cli.testing.readTextFile
import com.asyncapi.kmp.cli.testing.withWorld
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

/** G.011: `generate fromTemplate <doc> html` with the built-in `html` set (D39). Smoke only. */
class HtmlSetCommandTest {
    private val streetlights = readTextFile("${TestPaths.REPO}/testing/oracle/inputs/asyncapi/streetlights-kafka.yml")

    @Test
    fun `generates index html with the bundle`() = runTest(timeout = 5.minutes) {
        withWorld {
            write("doc.yml", streetlights)
            val r = run("generate", "fromTemplate", "doc.yml", "html", "-o", "out")
            assertEquals(0, r.exitCode, r.stderr + r.stdout)
            assertEquals("Check out your shiny new generated files at out.\n", r.stdout)
            val html = read(path("work/out/index.html"))
            assertTrue(html.startsWith("<!DOCTYPE html>"))
            assertTrue("<script id=\"asyncapi-document\" type=\"application/json\">" in html)
            assertTrue("Streetlights Kafka API" in html)
            assertTrue("AsyncApiStandalone" in read(path("work/out/js/asyncapi-ui.min.js")))
            assertTrue("AsyncApiStandalone.render" in read(path("work/out/js/app.js")))
            assertTrue(read(path("work/out/css/asyncapi.min.css")).isNotEmpty())
        }
    }

    @Test
    fun `params and singleFile`() = runTest(timeout = 5.minutes) {
        withWorld {
            write("doc.yml", streetlights)
            val r = run("generate", "fromTemplate", "doc.yml", "html", "-o", "out", "-p", "singleFile=true", "-p", "outFilename=docs.html", "-p", "baseHref=/x/")
            assertEquals(0, r.exitCode, r.stderr + r.stdout)
            val files = services.listTree(path("work/out")).map { it.removePrefix(path("work/out")).trimStart('/', '\\') }
            assertEquals(listOf("docs.html"), files)
            val html = read(path("work/out/docs.html"))
            assertTrue("<base href=\"/x/\">" in html)
            assertTrue("AsyncApiStandalone" in html)
            assertFalse("src=\"js/" in html)
        }
    }

    @Test
    fun `invalid param exits with a diagnostic`() = runTest(timeout = 5.minutes) {
        withWorld {
            write("doc.yml", streetlights)
            val r = run("generate", "fromTemplate", "doc.yml", "html", "-o", "out", "-p", "sidebarOrganization=nope", "--json")
            assertTrue(r.exitCode != 0, r.stdout)
        }
    }
}
