package com.asyncapi.kmp.parser;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.asyncapi.kmp.parser.bundle.BundleOptions;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.Test;

/** The parser API as Java sees it (D9): `@JvmOverloads` constructors, builders and `fromText`, blocking facade. */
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

    /** Builders (M6.016): set a late param only; `toBuilder` round-trips. */
    @Test
    public void builders() {
        AsyncApiParserOptions options = AsyncApiParserOptions.builder()
            .invalidTraitHandling(InvalidTraitHandling.COLLECT_AND_SKIP)
            .build();
        assertEquals(new AsyncApiParserOptions().getRefParserOptions(), options.getRefParserOptions());
        assertEquals(InvalidTraitHandling.COLLECT_AND_SKIP, options.getInvalidTraitHandling());
        assertEquals(options, options.toBuilder().build());

        TraitRule rule = TraitRule.builder(List.of("$.channels.*"), "channel")
            .mode(TraitMode.REJECT)
            .addForbiddenField("address")
            .build();
        assertEquals(new TraitRule(List.of("$.channels.*"), "channel", List.of("traits"), java.util.Set.of("address"), false, TraitMode.REJECT), rule);
        assertEquals(rule, rule.toBuilder().build());
        assertEquals(List.of("x-traits"), rule.toBuilder().selectors(List.of("x-traits")).build().getSelectors());

        BundleOptions bundle = BundleOptions.builder().xOrigin(true).addFile("extra.yaml").build();
        assertEquals(true, bundle.getXOrigin());
        assertEquals(List.of("extra.yaml"), bundle.getFiles());
        assertEquals(bundle, bundle.toBuilder().build());
    }

    @Test
    public void blockingFacade() {
        AsyncApiDocument document = JavaAsyncApiParser.fromText(DOC).dereference().applyTraits().getDocument();
        assertEquals(3, document.getVersion().getMajor());
        assertEquals("events", document.channels().get(0).getId());
    }
}
