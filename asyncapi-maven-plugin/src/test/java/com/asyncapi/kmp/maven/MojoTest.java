package com.asyncapi.kmp.maven;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.apache.maven.model.Build;
import org.apache.maven.plugin.MojoFailureException;
import org.apache.maven.plugin.logging.SystemStreamLog;
import org.apache.maven.project.MavenProject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Mojos run programmatically with a stub {@link MavenProject} (the real `mvn` run is the mavenIntegrationTest task). */
class MojoTest {
    @TempDir
    Path dir;

    private MavenProject project() throws IOException {
        Files.createDirectories(dir.resolve("src/main/asyncapi/schemas"));
        Files.writeString(dir.resolve("src/main/asyncapi/asyncapi.yml"), String.join("\n",
            "asyncapi: 3.0.0",
            "info: {title: Account Service, version: 1.0.0}",
            "channels:",
            "  userSignedUp:",
            "    messages:",
            "      UserSignedUp:",
            "        payload: {$ref: './schemas/user.yml'}",
            "operations:",
            "  send:",
            "    action: send",
            "    channel: {$ref: '#/channels/userSignedUp'}",
            ""));
        Files.writeString(dir.resolve("src/main/asyncapi/schemas/user.yml"),
            "title: UserSignedUp\ntype: object\nproperties:\n  email: {type: string}\n");
        MavenProject project = new MavenProject();
        project.setFile(dir.resolve("pom.xml").toFile());
        Build build = new Build();
        build.setDirectory(dir.resolve("target").toString());
        project.getModel().setBuild(build);
        return project;
    }

    private <T extends AbstractAsyncApiMojo> T configure(T mojo, MavenProject project, String out) {
        mojo.project = project;
        mojo.inputSpec = "src/main/asyncapi/asyncapi.yml";
        mojo.outputDirectory = dir.resolve(out).toFile();
        mojo.forceWrite = true;
        mojo.addCompileSourceRoot = true;
        return mojo;
    }

    @Test
    void modelsGoalWritesModelsAndAddsSourceRoot() throws Exception {
        MavenProject project = project();
        ModelsMojo mojo = configure(new ModelsMojo(), project, "target/models");
        mojo.models = new Models("java", "com.example.model");
        mojo.execute();
        File model = dir.resolve("target/models/UserSignedUp.java").toFile();
        assertTrue(model.isFile());
        assertTrue(project.getCompileSourceRoots().contains(dir.resolve("target/models").toFile().getAbsolutePath()));
        // unchanged input + config: skipped (file deleted stays deleted)
        Files.delete(model.toPath());
        mojo.execute();
        assertTrue(!model.isFile());
        // config change regenerates
        mojo.models.packageName = "com.example.other";
        mojo.execute();
        assertTrue(model.isFile());
    }

    @Test
    void generateGoalRunsTemplateSetAndModels() throws Exception {
        MavenProject project = project();
        GenerateMojo mojo = configure(new GenerateMojo(), project, "target/gen");
        mojo.templateSet = "markdown";
        mojo.options = Map.of("outFilename", "API.md");
        mojo.models = new Models("java", "com.example.model");
        mojo.execute();
        assertTrue(Files.readString(dir.resolve("target/gen/API.md")).contains("Account Service"));
        assertTrue(dir.resolve("target/gen/src/main/java/UserSignedUp.java").toFile().isFile());
        assertEquals(List.of(dir.resolve("target/gen/src/main/java").toFile().getAbsolutePath()), project.getCompileSourceRoots());
    }

    @Test
    void warningsGoToTheMavenLog() throws Exception {
        String warning = "asyncapi: Failed to convert anonymous_schema_2 to MetaModel, defaulting to AnyModel";
        MavenProject project = project();
        assertEquals(List.of(), warnings(configure(new ModelsMojo(), project, "target/quiet")));
        Files.writeString(dir.resolve("src/main/asyncapi/schemas/user.yml"),
            "title: UserSignedUp\ntype: object\nproperties:\n  extra: {}\n");
        assertEquals(List.of(warning), warnings(configure(new ModelsMojo(), project, "target/models")));
        Files.createDirectories(dir.resolve("set"));
        Files.writeString(dir.resolve("set/asyncapi-template.yaml"), "name: m\nmodels: {language: java}\n");
        GenerateMojo generate = configure(new GenerateMojo(), project, "target/gen");
        generate.templateSet = "set"; // its models and <models> give the same warning
        assertEquals(List.of(warning), warnings(generate));
    }

    private static List<String> warnings(AbstractAsyncApiMojo mojo) throws Exception {
        List<String> warnings = new ArrayList<>();
        mojo.setLog(new SystemStreamLog() {
            @Override
            public void warn(CharSequence content) {
                warnings.add(content.toString());
            }
        });
        mojo.models = new Models("java", "com.example.model");
        mojo.execute();
        return warnings;
    }

    @Test
    void failuresAreMojoFailureExceptions() throws Exception {
        MavenProject project = project();
        GenerateMojo mojo = configure(new GenerateMojo(), project, "target/gen");
        mojo.templateSet = "no-such-set";
        MojoFailureException e = assertThrows(MojoFailureException.class, mojo::execute);
        assertTrue(e.getMessage().contains("TEMPLATE_NOT_FOUND"), e.getMessage());
    }

    @Test
    void skip() throws Exception {
        ModelsMojo mojo = configure(new ModelsMojo(), project(), "target/models");
        mojo.skip = true;
        mojo.execute();
        assertTrue(!dir.resolve("target/models").toFile().exists());
    }
}
