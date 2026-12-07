package com.asyncapi.kmp.parser;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.Test;

/** The parser API as Java sees it (D9): `@JvmOverloads` constructors and `fromText`, blocking facade. */
public class ParserJavaApiTest {
    private static final String DOC = String.join("\n",
        "asyncapi: 3.0.0",
        "info:",
        "  title: t",
        "  version: 1.0.0",
        "channels:",
        "  events:",
        "    messages:",
        "      Event:",
        "        name: Event",
        "");

    @Test
    public void jvmOverloads() {
        AsyncApiParserOptions options = new AsyncApiParserOptions();
        assertEquals(InvalidTraitHandling.FAIL, options.getInvalidTraitHandling());
        AsyncApiParser parser = AsyncApiParser.fromText(DOC);
        AsyncApiParser.fromText(DOC, "memory://other");
        new AsyncApiParser("memory://anonymous");
        assertEquals("memory://anonymous", parser.getUri());

        AsyncApiVersion version = new AsyncApiVersion("3.0.0", 3, 0, 0);
        assertNull(version.getSuffix());
        AsyncApiDiagnostic diagnostic = new AsyncApiDiagnostic("CODE", AsyncApiDiagnosticSeverity.WARNING, "message");
        assertNull(diagnostic.getPointer());
        TraitRule rule = new TraitRule(List.of("$.channels.*"), "channel");
        assertEquals(List.of("traits"), rule.getSelectors());
        Map<String, Object> root = new LinkedHashMap<>();
        assertTrue(new TraitsProcessor().apply(root, List.of(rule)).isEmpty());
        assertTrue(AsyncApiTraitPresets.forVersion(3).size() > 0);
    }

    @Test
    public void blockingFacade() {
        AsyncApiDocument document = JavaAsyncApiParser.fromText(DOC).dereference().applyTraits().getDocument();
        assertEquals(3, document.getVersion().getMajor());
        assertEquals("events", document.channels().get(0).getId());
    }
}
