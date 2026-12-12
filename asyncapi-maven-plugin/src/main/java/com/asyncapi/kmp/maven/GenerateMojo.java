package com.asyncapi.kmp.maven;

import com.asyncapi.kmp.engine.api.BlockingAsyncApiGeneration;
import com.asyncapi.kmp.engine.api.GenerationException;
import com.asyncapi.kmp.engine.api.GenerationReport;
import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.apache.maven.plugins.annotations.LifecyclePhase;
import org.apache.maven.plugins.annotations.Mojo;
import org.apache.maven.plugins.annotations.Parameter;

/**
 * Template set (+ the models of its manifest), same as {@code asyncapi generate fromTemplate <inputSpec> <templateSet>
 * -o <outputDirectory>}. With {@code <models>}, also generates Modelina models (default into
 * {@code <outputDirectory>/src/main/java}).
 */
@Mojo(name = "generate", defaultPhase = LifecyclePhase.GENERATE_SOURCES, threadSafe = true)
public class GenerateMojo extends AbstractAsyncApiMojo {
    /** Built-in name (markdown, html), directory, .zip, https zip, git+https://...#ref, classpath:dir or jar:file:x.jar!/dir. */
    @Parameter(property = "asyncapi.templateSet", required = true)
    String templateSet;

    /** Run helpers/*.js of remote (https, git) template sets (D38). */
    @Parameter(property = "asyncapi.trustTemplateScripts", defaultValue = "false")
    boolean trustTemplateScripts;

    /** YAML/JSON file of template options; {@code <options>} override it. */
    @Parameter
    File configFile;

    @Override
    String goal() {
        return "generate";
    }

    @Override
    List<GenerationReport> generate(BlockingAsyncApiGeneration generation) throws GenerationException {
        List<GenerationReport> reports = new ArrayList<>();
        reports.add(generation.fromTemplate(Requests.template(
            inputSpec, templateSet, outputDirectory, options, noOverwrite, forceWrite, trustTemplateScripts, configFile)));
        if (models != null) {
            reports.add(generation.models(Requests.models(inputSpec, modelsDirectory(), models)));
        }
        return reports;
    }

    @Override
    Map<String, Object> goalConfig() {
        Map<String, Object> config = new LinkedHashMap<>();
        config.put("templateSet", templateSet);
        config.put("trustTemplateScripts", trustTemplateScripts);
        config.put("configFile", configFile);
        return config;
    }

    @Override
    void addSourceRoots() {
        addCompileRoot(new File(outputDirectory, "src/main/java"));
        addTestRoot(new File(outputDirectory, "src/test/java"));
        if (models != null) addCompileRoot(modelsDirectory());
    }

    private File modelsDirectory() {
        return models.outputDirectory != null ? models.outputDirectory : new File(outputDirectory, "src/main/java");
    }
}
