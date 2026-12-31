package com.asyncapi.kmp.maven;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Nested {@code <models>} configuration: Modelina (D29) options, same as {@code asyncapi generate models} flags.
 */
public class Models {
    /** Modelina language: java, kotlin, typescript, csharp, go, python, ... */
    String language;
    /** {@code --packageName} (Java, Kotlin, Go, Python, Dart, Scala). */
    String packageName;
    /** {@code --namespace} (C#, C++, PHP, Blood). */
    String namespace;
    /** {@code --preset} values: {@code name} or {@code name:k=v,k2=v2}. */
    List<String> presets = new ArrayList<>();
    /** {@code --option} values: generator options, dotted keys nest maps. */
    Map<String, String> options = new LinkedHashMap<>();
    /** {@code --config}: Modelina config file (YAML or JSON). */
    File configFile;
    /** {@code generate} goal only: where the models go (default {@code <outputDirectory>/src/main/java}). */
    File outputDirectory;

    public Models() {
    }

    Models(String language, String packageName) {
        this.language = language;
        this.packageName = packageName;
    }
}
