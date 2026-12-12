package com.asyncapi.kmp.maven;

import com.asyncapi.kmp.engine.api.ModelsRequest;
import com.asyncapi.kmp.engine.api.TemplateRequest;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Plugin configuration → asyncapi-cli generation requests, input kinds and the incremental-build fingerprint. */
final class Requests {
    private Requests() {
    }

    static ModelsRequest models(String inputSpec, File outputDirectory, Models models) {
        if (models == null || models.language == null || models.language.isBlank()) {
            throw new IllegalArgumentException("<models><language> is required (java, kotlin, typescript, ...)");
        }
        return new ModelsRequest(
            inputSpec,
            models.language,
            outputDirectory.getAbsolutePath(),
            models.packageName,
            models.namespace,
            nonNull(models.presets),
            sorted(models.options),
            models.configFile == null ? null : models.configFile.getAbsolutePath());
    }

    static TemplateRequest template(
        String inputSpec,
        String templateSet,
        File outputDirectory,
        Map<String, String> options,
        List<String> noOverwrite,
        boolean forceWrite,
        boolean trustTemplateScripts,
        File configFile) {
        if (templateSet == null || templateSet.isBlank()) {
            throw new IllegalArgumentException("<templateSet> is required (built-in name, directory, zip, https, git+https or classpath:)");
        }
        return new TemplateRequest(
            inputSpec,
            templateSet,
            outputDirectory.getAbsolutePath(),
            sorted(options),
            nonNull(noOverwrite),
            forceWrite,
            trustTemplateScripts,
            false,
            configFile == null ? null : configFile.getAbsolutePath());
    }

    /** Local file input (incremental builds); {@code classpath:}, {@code jar:} and URLs always regenerate. */
    static boolean isLocalFile(String inputSpec) {
        String s = inputSpec.trim();
        return !(s.startsWith("classpath:") || s.startsWith("jar:") || s.startsWith("http://") || s.startsWith("https://"));
    }

    /** SHA-256 hex of the input bytes and every configuration entry (sorted, so map order does not matter). */
    static String fingerprint(byte[] input, Map<String, ?> config) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            digest.update(input);
            for (Map.Entry<String, ?> e : new TreeMap<>(config).entrySet()) {
                digest.update((e.getKey() + "=" + canonical(e.getValue()) + "\n").getBytes(StandardCharsets.UTF_8));
            }
            StringBuilder hex = new StringBuilder();
            for (byte b : digest.digest()) hex.append(String.format("%02x", b));
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String canonical(Object value) {
        if (value instanceof Map<?, ?> map) {
            TreeMap<String, String> out = new TreeMap<>();
            map.forEach((k, v) -> out.put(String.valueOf(k), canonical(v)));
            return out.toString();
        }
        if (value instanceof Models m) {
            return canonical(Map.of(
                "language", String.valueOf(m.language),
                "packageName", String.valueOf(m.packageName),
                "namespace", String.valueOf(m.namespace),
                "presets", String.valueOf(m.presets),
                "options", m.options == null ? Map.of() : m.options,
                "configFile", String.valueOf(m.configFile),
                "outputDirectory", String.valueOf(m.outputDirectory)));
        }
        return String.valueOf(value);
    }

    private static <T> List<T> nonNull(List<T> list) {
        return list == null ? List.of() : new ArrayList<>(list);
    }

    private static Map<String, String> sorted(Map<String, String> map) {
        return map == null ? Map.of() : new TreeMap<>(map);
    }
}
