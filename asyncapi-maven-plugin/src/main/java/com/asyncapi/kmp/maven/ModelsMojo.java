package com.asyncapi.kmp.maven;

import com.asyncapi.kmp.engine.api.BlockingAsyncApiGeneration;
import com.asyncapi.kmp.engine.api.GenerationException;
import com.asyncapi.kmp.engine.api.GenerationReport;
import java.util.List;
import java.util.Map;
import org.apache.maven.plugins.annotations.LifecyclePhase;
import org.apache.maven.plugins.annotations.Mojo;

/** Modelina models, same as {@code asyncapi generate models <language> <inputSpec> -o <outputDirectory>}. */
@Mojo(name = "models", defaultPhase = LifecyclePhase.GENERATE_SOURCES, threadSafe = true)
public class ModelsMojo extends AbstractAsyncApiMojo {
    @Override
    String goal() {
        return "models";
    }

    @Override
    List<GenerationReport> generate(BlockingAsyncApiGeneration generation) throws GenerationException {
        return List.of(generation.models(Requests.models(inputSpec, outputDirectory, models)));
    }

    @Override
    Map<String, Object> goalConfig() {
        return Map.of();
    }

    @Override
    void addSourceRoots() {
        addCompileRoot(outputDirectory);
    }
}
