package com.asyncapi.kmp.maven;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.asyncapi.kmp.engine.api.ModelsRequest;
import com.asyncapi.kmp.engine.api.TemplateRequest;
import java.io.File;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class RequestsTest {
    @Test
    void modelsConfigMapsToModelsRequest() {
        Models models = new Models("java", "com.example");
        models.presets = List.of("jackson");
        models.options = new LinkedHashMap<>(Map.of("collectionType", "List"));
        models.configFile = new File("modelina.yml");
        ModelsRequest request = Requests.models("api.yml", new File("out"), models);
        assertEquals("api.yml", request.getInput());
        assertEquals("java", request.getLanguage());
        assertEquals(new File("out").getAbsolutePath(), request.getOutputDirectory());
        assertEquals("com.example", request.getPackageName());
        assertEquals(List.of("jackson"), request.getPresets());
        assertEquals(Map.of("collectionType", "List"), request.getOptions());
        assertEquals(new File("modelina.yml").getAbsolutePath(), request.getConfigFile());
    }

    @Test
    void modelsWithoutLanguageIsAConfigError() {
        assertThrows(IllegalArgumentException.class, () -> Requests.models("api.yml", new File("out"), new Models()));
        assertThrows(IllegalArgumentException.class, () -> Requests.models("api.yml", new File("out"), null));
    }

    @Test
    void templateConfigMapsToTemplateRequest() {
        TemplateRequest request = Requests.template(
            "classpath:apis/a.yml", "classpath:sets/sdk", new File("out"), Map.of("toc", "false"), null, true, false, null);
        assertEquals("classpath:sets/sdk", request.getTemplateSet());
        assertEquals(Map.of("toc", "false"), request.getOptions());
        assertEquals(List.of(), request.getNoOverwrite());
        assertTrue(request.getForceWrite());
        assertFalse(request.getTrustTemplateScripts());
        assertThrows(IllegalArgumentException.class,
            () -> Requests.template("a.yml", " ", new File("out"), null, null, true, false, null));
    }

    @Test
    void onlyLocalFilesAreIncremental() {
        assertTrue(Requests.isLocalFile("src/main/asyncapi/api.yml"));
        assertFalse(Requests.isLocalFile("classpath:apis/api.yml"));
        assertFalse(Requests.isLocalFile("jar:file:apis.zip!/api.yml"));
        assertFalse(Requests.isLocalFile("https://example.com/api.yml"));
    }

    @Test
    void fingerprintDependsOnInputAndConfigNotOnMapOrder() {
        Map<String, Object> a = new LinkedHashMap<>();
        a.put("x", "1");
        a.put("options", new LinkedHashMap<>(Map.of("a", "1", "b", "2")));
        Map<String, Object> b = new LinkedHashMap<>();
        b.put("options", new LinkedHashMap<>(Map.of("b", "2", "a", "1")));
        b.put("x", "1");
        byte[] input = "asyncapi: 3.0.0".getBytes();
        assertEquals(Requests.fingerprint(input, a), Requests.fingerprint(input, b));
        assertNotEquals(Requests.fingerprint(input, a), Requests.fingerprint("asyncapi: 3.1.0".getBytes(), a));
        b.put("x", "2");
        assertNotEquals(Requests.fingerprint(input, a), Requests.fingerprint(input, b));
    }
}
