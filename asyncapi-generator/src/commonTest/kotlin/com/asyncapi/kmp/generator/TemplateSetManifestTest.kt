package com.asyncapi.kmp.generator

import com.asyncapi.kmp.modelina.config.ModelinaLanguage
import com.asyncapi.kmp.parser.AsyncApiDiagnostic
import com.asyncapi.kmp.parser.AsyncApiDiagnosticSeverity
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TemplateSetManifestTest {
    private val full = """
        name: java-sdk
        description: Java SDK
        asyncapi: ">=3.0.0 <4.0.0"
        options:
          packageName: {type: string, description: Java package, required: true}
          style: {type: enum, values: [imperative, reactive], default: imperative}
          useLombok: {type: boolean, default: false}
          maxRetries: {type: number, default: 3}
          header: {}
        models:
          language: java
          presets: [common]
        templates:
          - slot: common
            template: pom.xml.hbs
            target: pom.xml
            overwrite: false
          - slot: producerByService
            template: src/Producer.java.hbs
            target: "{{serviceName}}.java"
            when: "{{options.useLombok}}"
    """.trimIndent()

    private fun valid(map: Map<String, Any?>): TemplateSetManifest {
        val result = TemplateSetManifest.fromMap(map)
        assertEquals(emptyList(), result.diagnostics.filter { it.severity == AsyncApiDiagnosticSeverity.ERROR })
        return assertNotNull(result.manifest)
    }

    private fun errors(value: Any?): List<Pair<String?, String>> {
        val result = TemplateSetManifest.fromMap(value)
        assertNull(result.manifest)
        assertFalse(result.isValid)
        return result.diagnostics.filter { it.severity == AsyncApiDiagnosticSeverity.ERROR }.map { it.pointer to it.message }
    }

    private fun minimal(vararg extra: Pair<String, Any?>): Map<String, Any?> =
        linkedMapOf<String, Any?>(
            "name" to "set",
            "templates" to listOf(mapOf("slot" to "common", "template" to "a.hbs", "target" to "a.txt")),
        ).apply { putAll(extra) }

    @Test
    fun `parses a full manifest`() = runTest {
        val result = TemplateSetManifest.parse(full)
        assertEquals(emptyList(), result.diagnostics)
        val m = assertNotNull(result.manifest)
        assertEquals("java-sdk", m.name)
        assertEquals("Java SDK", m.description)
        assertEquals(">=3.0.0 <4.0.0", m.asyncapi)
        assertEquals(listOf("packageName", "style", "useLombok", "maxRetries", "header"), m.options.map { it.name })
        val style = assertNotNull(m.option("style"))
        assertEquals(TemplateOptionType.ENUM, style.type)
        assertEquals(listOf("imperative", "reactive"), style.values)
        assertEquals("imperative", style.defaultValue)
        assertEquals(true, m.option("packageName")?.required)
        assertEquals("Java package", m.option("packageName")?.description)
        assertEquals(false, m.option("useLombok")?.defaultValue)
        assertEquals(3L, m.option("maxRetries")?.defaultValue)
        assertEquals(TemplateOptionType.STRING, m.option("header")?.type)
        assertNull(m.option("header")?.defaultValue)
        assertEquals(ModelinaLanguage.JAVA, m.models?.language)
        assertEquals(listOf("common"), m.models?.presets?.map { it.name })
        val (pom, producer) = m.templates
        assertEquals(TemplateSlot.COMMON, pom.slot)
        assertEquals("pom.xml.hbs", pom.template)
        assertEquals("pom.xml", pom.target)
        assertNull(pom.condition)
        assertFalse(pom.overwrite)
        assertEquals(TemplateSlot.PRODUCER_BY_SERVICE, producer.slot)
        assertEquals("{{serviceName}}.java", producer.target)
        assertEquals("{{options.useLombok}}", producer.condition)
        assertTrue(producer.overwrite)
    }

    @Test
    fun `every D36 slot is accepted`() {
        val ids = listOf(
            "common", "producer", "producerByService", "producerByOperation", "producerByChannel",
            "consumer", "consumerByService", "consumerByOperation", "consumerByChannel", "byMessage", "bySchema", "byServer",
        )
        val m = valid(minimal("templates" to ids.map { mapOf("slot" to it, "template" to "t.hbs", "target" to "t") }))
        assertEquals(TemplateSlot.entries.toList(), m.templates.map { it.slot })
        assertEquals(ids, m.templates.map { it.slot.id })
    }

    @Test
    fun `YAML syntax error is a diagnostic`() = runTest {
        val result = TemplateSetManifest.parse("name: [unclosed", source = "sets/x/asyncapi-template.yaml")
        assertNull(result.manifest)
        val d = result.diagnostics.single()
        assertEquals(TemplateSetManifest.MANIFEST_INVALID, d.code)
        assertEquals("", d.pointer)
        assertEquals("sets/x/asyncapi-template.yaml", d.source)
        assertTrue(d.message.startsWith("cannot parse YAML"), d.message)
    }

    @Test
    fun `manifest must be an object with a name`() {
        assertEquals(listOf<Pair<String?, String>>("" to "expected object (got list)"), errors(listOf(1)))
        assertEquals(listOf<Pair<String?, String>>("/name" to "required"), errors(minimal().minus("name")))
        assertEquals(listOf<Pair<String?, String>>("/name" to "expected string (got number)"), errors(minimal("name" to 1)))
    }

    @Test
    fun `no templates and no models is an error, models alone is fine`() {
        assertEquals(listOf<Pair<String?, String>>("" to "template set declares no templates and no models"), errors(mapOf("name" to "x")))
        assertEquals(ModelinaLanguage.TYPESCRIPT, valid(mapOf("name" to "x", "models" to mapOf("language" to "typescript"))).models?.language)
    }

    @Test
    fun `invalid template entries`() {
        val e = errors(
            minimal(
                "templates" to listOf(
                    mapOf("slot" to "producers", "template" to "a.hbs", "target" to "a"),
                    mapOf("slot" to "common"),
                    mapOf("slot" to "common", "template" to "../x.hbs", "target" to "a", "overwrite" to "yes"),
                    mapOf("slot" to "common", "template" to "/abs.hbs", "target" to "a"),
                    "nope",
                ),
            ),
        )
        assertEquals(
            listOf<Pair<String?, String>>(
                "/templates/0/slot" to "unknown slot 'producers' (expected one of: common, producer, producerByService, " +
                    "producerByOperation, producerByChannel, consumer, consumerByService, consumerByOperation, " +
                    "consumerByChannel, byMessage, bySchema, byServer)",
                "/templates/1/template" to "required",
                "/templates/1/target" to "required",
                "/templates/2/template" to "must be a relative path inside the set (got '../x.hbs')",
                "/templates/2/overwrite" to "expected boolean (got string)",
                "/templates/3/template" to "must be a relative path inside the set (got '/abs.hbs')",
                "/templates/4" to "expected object (got string)",
            ),
            e,
        )
        assertEquals(listOf<Pair<String?, String>>("/templates" to "expected list (got object)"), errors(minimal("templates" to mapOf("a" to 1))))
    }

    @Test
    fun `invalid options`() {
        val e = errors(
            minimal(
                "options" to linkedMapOf(
                    "a" to mapOf("type" to "int"),
                    "b" to mapOf("type" to "enum"),
                    "c" to mapOf("type" to "boolean", "default" to "maybe"),
                    "d" to mapOf("type" to "enum", "values" to listOf("x", "y"), "default" to "z"),
                    "e" to mapOf("type" to "number", "default" to "ten", "required" to "yes"),
                    "f" to mapOf("values" to listOf("x")),
                    "g=h" to emptyMap<String, Any?>(),
                    "i" to "string",
                ),
            ),
        )
        assertEquals(
            listOf<Pair<String?, String>>(
                "/options/a/type" to "unknown type 'int' (expected one of: string, boolean, number, enum, file)",
                "/options/b/values" to "required (non-empty) for enum options",
                "/options/c/default" to "expected boolean (true or false), got 'maybe'",
                "/options/d/default" to "expected one of: x, y; got 'z'",
                "/options/e/required" to "expected boolean (got string)",
                "/options/e/default" to "expected number, got 'ten'",
                "/options/f/values" to "only for enum options",
                "/options/g=h" to "invalid option name 'g=h' (non-empty, no '=')",
                "/options/i" to "expected object (got string)",
            ),
            e,
        )
    }

    @Test
    fun `invalid asyncapi range`() {
        assertEquals(listOf<Pair<String?, String>>("/asyncapi" to "invalid version range '>=three'"), errors(minimal("asyncapi" to ">=three")))
    }

    @Test
    fun `invalid models config is reported under models`() {
        val e = errors(minimal("models" to mapOf("language" to "cobol")))
        assertEquals(1, e.size)
        assertEquals("/models/language", e.single().first)
        assertTrue(e.single().second.startsWith("unknown language 'cobol'"), e.single().second)
        val p = errors(minimal("models" to mapOf("language" to "java", "presets" to listOf("nope"))))
        assertEquals("/models/presets/0/name", p.single().first)
    }

    @Test
    fun `models target is not part of the Modelina config`() { // OQ27 (7)
        val m = valid(minimal("models" to mapOf("target" to "src/{{dotPath pkg}}", "language" to "java")))
        assertEquals("src/{{dotPath pkg}}", m.modelsTarget)
        assertEquals(ModelinaLanguage.JAVA, m.models?.language)
        assertEquals("/models/target", errors(minimal("models" to mapOf("target" to 1, "language" to "java"))).single().first)
    }

    @Test
    fun `handlebars compile options`() {
        val default = valid(minimal()).handlebars
        assertFalse(default.compat || default.ignoreStandalone || default.preventIndent)
        val m = valid(minimal("handlebars" to mapOf("compat" to true, "ignoreStandalone" to true)))
        assertTrue(m.handlebars.compat && m.handlebars.ignoreStandalone)
        assertFalse(m.handlebars.preventIndent)
        assertEquals(listOf("/handlebars/compat" to "expected boolean (got string)"), errors(minimal("handlebars" to mapOf("compat" to "yes"))))
        assertEquals(listOf("/handlebars" to "expected object (got boolean)"), errors(minimal("handlebars" to true)))
        val unknown = TemplateSetManifest.fromMap(minimal("handlebars" to mapOf("strict" to true)))
        assertNotNull(unknown.manifest)
        assertEquals(listOf("/handlebars/strict"), unknown.diagnostics.map { it.pointer })
    }

    @Test
    fun `unknown keys are warnings`() {
        val result = TemplateSetManifest.fromMap(
            minimal(
                "partials" to "p/",
                "templates" to listOf(mapOf("slot" to "common", "template" to "a.hbs", "target" to "a", "format" to "java")),
            ),
        )
        assertNotNull(result.manifest)
        assertEquals(
            listOf("/partials", "/templates/0/format"),
            result.diagnostics.map { assertEquals(AsyncApiDiagnosticSeverity.WARNING, it.severity); it.pointer },
        )
        assertTrue(result.diagnostics.all { it.code == TemplateSetManifest.MANIFEST_UNKNOWN_KEY })
    }

    // --- options resolution ----------------------------------------------------------------------------------------

    private val manifest by lazy {
        valid(
            minimal(
                "options" to linkedMapOf(
                    "packageName" to mapOf("required" to true),
                    "style" to mapOf("type" to "enum", "values" to listOf("imperative", "reactive"), "default" to "imperative"),
                    "useLombok" to mapOf("type" to "boolean", "default" to false),
                    "maxRetries" to mapOf("type" to "number"),
                    "header" to mapOf("type" to "string"),
                ),
            ),
        )
    }

    private fun messages(diagnostics: List<AsyncApiDiagnostic>) = diagnostics.map { it.code to it.message }

    @Test
    fun `defaults, -p text converted to types, declaration order`() {
        val r = manifest.resolveOptions(listOf("maxRetries=5", "useLombok=TRUE", "packageName=com.acme", "header=a=b"))
        assertEquals(emptyList(), r.diagnostics)
        assertTrue(r.isValid)
        assertEquals(
            mapOf("packageName" to "com.acme", "style" to "imperative", "useLombok" to true, "maxRetries" to 5L, "header" to "a=b"),
            r.values,
        )
        assertEquals(listOf("packageName", "style", "useLombok", "maxRetries", "header"), r.values!!.keys.toList())
        assertEquals(1.5, manifest.resolveOptions(listOf("packageName=x", "maxRetries=1.5")).values!!["maxRetries"])
        assertEquals(-2L, manifest.resolveOptions(listOf("packageName=x", "maxRetries= -2 ")).values!!["maxRetries"])
    }

    @Test
    fun `-p wins over config, config over defaults, last -p wins`() {
        val r = manifest.resolveOptions(
            listOf("style=reactive", "packageName=a", "packageName=b"),
            mapOf("style" to "imperative", "useLombok" to true, "maxRetries" to 7, "header" to 1.0, "packageName" to "c"),
        )
        assertEquals(
            mapOf("packageName" to "b", "style" to "reactive", "useLombok" to true, "maxRetries" to 7L, "header" to "1"),
            r.values,
        )
    }

    @Test
    fun `file options pass values through`() {
        val m = valid(minimal("options" to mapOf("fm" to mapOf("type" to "file"))))
        assertEquals(TemplateOptionType.FILE, m.options.single().type)
        assertEquals("a.yaml", m.resolveOptions(listOf("fm=a.yaml")).values!!["fm"])
        val parsed = mapOf("title" to "x")
        assertEquals(parsed, m.resolveOptions(config = mapOf("fm" to parsed)).values!!["fm"])
    }

    @Test
    fun `missing required option`() {
        val r = manifest.resolveOptions()
        assertNull(r.values)
        assertEquals(listOf(TemplateSetManifest.OPTION_REQUIRED to "template set 'set' requires option 'packageName'"), messages(r.diagnostics))
        assertEquals(listOf(TemplateSetManifest.OPTION_REQUIRED), manifest.resolveOptions(config = mapOf("packageName" to null)).diagnostics.map { it.code })
    }

    @Test
    fun `wrong types, unknown options and malformed parameters`() {
        val r = manifest.resolveOptions(
            listOf("packageName=x", "style=functional", "useLombok=yes", "maxRetries=1e400", "pakageName=y", "novalue", "=v"),
            mapOf("header" to listOf("a"), "zzz" to 1),
        )
        assertNull(r.values)
        assertEquals(
            listOf(
                TemplateSetManifest.OPTION_INVALID to "invalid parameter 'novalue': expected name=value",
                TemplateSetManifest.OPTION_INVALID to "invalid parameter '=v': expected name=value",
                TemplateSetManifest.OPTION_UNKNOWN to "template set 'set' has no option 'zzz'",
                TemplateSetManifest.OPTION_UNKNOWN to "template set 'set' has no option 'pakageName' (did you mean 'packageName'?)",
                TemplateSetManifest.OPTION_INVALID to "option 'style': expected one of: imperative, reactive; got 'functional'",
                TemplateSetManifest.OPTION_INVALID to "option 'useLombok': expected boolean (true or false), got 'yes'",
                TemplateSetManifest.OPTION_INVALID to "option 'maxRetries': expected number, got '1e400'",
                TemplateSetManifest.OPTION_INVALID to "option 'header': expected string",
            ),
            messages(r.diagnostics),
        )
    }

    // --- asyncapi range ----------------------------------------------------------------------------------------------

    private fun accepts(range: String?, version: String): Boolean {
        val m = valid(if (range == null) minimal() else minimal("asyncapi" to range))
        return m.checkDocument(mapOf("asyncapi" to version)) == null
    }

    @Test
    fun `document version checked against the range`() {
        assertTrue(accepts(null, "3.0.0"))
        assertTrue(accepts(null, "3.1.0"))
        assertTrue(accepts(">=3.0.0 <4.0.0", "3.1.0"))
        assertTrue(accepts(">= 3.0.0 < 3.1.0", "3.0.0"))
        assertFalse(accepts(">=3.0.0 <3.1.0", "3.1.0"))
        assertTrue(accepts("^3.0.0", "3.9.1"))
        assertTrue(accepts("~3.0.0", "3.0.5"))
        assertFalse(accepts("~3.0.0", "3.1.0"))
        assertTrue(accepts("3.x", "3.1.0"))
        assertTrue(accepts("3.0", "3.0.2"))
        assertFalse(accepts("3.0", "3.1.0"))
        assertTrue(accepts("3.0.0", "3.0.0-rc1"))
        assertTrue(accepts("3.0.0 || 3.1.0", "3.1.0"))
        assertFalse(accepts("3.0.0 || 3.1.0", "3.2.0"))
        assertTrue(accepts("*", "3.5.0"))
        assertTrue(accepts(">3.0", "3.1.0"))
        assertFalse(accepts(">3.0", "3.0.9"))
        assertTrue(accepts("<=3.0", "3.0.9"))
        assertFalse(accepts("<=3.0", "3.1.0"))

        val out = valid(minimal("asyncapi" to "3.1.0")).checkDocument(mapOf("asyncapi" to "3.0.0"))
        assertEquals(TemplateSetManifest.VERSION_OUT_OF_RANGE, out?.code)
        assertEquals("/asyncapi", out?.pointer)
        assertEquals("AsyncAPI version '3.0.0' is not accepted by template set 'set' (asyncapi: '3.1.0')", out?.message)
    }

    @Test
    fun `2_x documents are rejected whatever the range`() {
        val d = valid(minimal("asyncapi" to "*")).checkDocument(mapOf("asyncapi" to "2.6.0"))
        assertEquals(AsyncApiSemantics.VERSION_UNSUPPORTED, d?.code)
    }

    @Test
    fun `malformed ranges`() {
        for (range in listOf("", "  ", ">=", ">= >= 3.0.0", "3.x.1", "abc", "3.0.0 ||", "^", ">*")) {
            assertEquals("/asyncapi", errors(minimal("asyncapi" to range)).single().first, range)
        }
    }

    @Test
    fun `option names equal to context keys are rejected`() {
        val r = TemplateSetManifest.fromMap(
            mapOf(
                "name" to "x",
                "options" to mapOf("serviceName" to mapOf("type" to "string"), "role" to emptyMap<String, Any?>(), "asyncapi" to emptyMap<String, Any?>(), "ok" to emptyMap<String, Any?>()),
                "templates" to listOf(mapOf("slot" to "common", "template" to "a.hbs", "target" to "a")),
            ),
        )
        assertEquals(null, r.manifest)
        assertEquals(listOf("/options/serviceName", "/options/role", "/options/asyncapi"), r.diagnostics.map { it.pointer })
        assertTrue(r.diagnostics.all { "reserved" in it.message })
    }
}
