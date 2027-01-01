package com.asyncapi.kmp.maven;

import com.asyncapi.kmp.engine.api.BlockingAsyncApiGeneration;
import com.asyncapi.kmp.engine.api.GenerationException;
import com.asyncapi.kmp.engine.api.GenerationReport;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.apache.maven.plugin.AbstractMojo;
import org.apache.maven.plugin.MojoExecution;
import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.plugin.MojoFailureException;
import org.apache.maven.plugins.annotations.Parameter;
import org.apache.maven.project.MavenProject;

/** Shared configuration and flow of the goals: incremental stamp, generation, diagnostics, source roots. */
abstract class AbstractAsyncApiMojo extends AbstractMojo {
    @Parameter(defaultValue = "${project}", readonly = true, required = true)
    MavenProject project;

    @Parameter(defaultValue = "${mojoExecution}", readonly = true)
    MojoExecution mojoExecution;

    /** AsyncAPI document: file (relative to the project), {@code classpath:}, {@code jar:file:...!/path} or https URL. */
    @Parameter(property = "asyncapi.inputSpec", required = true)
    String inputSpec;

    /** Output directory. */
    @Parameter(property = "asyncapi.outputDirectory", defaultValue = "${project.build.directory}/generated-sources/asyncapi")
    File outputDirectory;

    /** Skip the goal. */
    @Parameter(property = "asyncapi.skip", defaultValue = "false")
    boolean skip;

    /** Write into a non-empty output directory or one with unstaged git changes ({@code --force-write}). */
    @Parameter(property = "asyncapi.forceWrite", defaultValue = "true")
    boolean forceWrite;

    /** Globs of files never overwritten once they exist ({@code --no-overwrite}). */
    @Parameter
    List<String> noOverwrite;

    /** Free-form template options ({@code -p name=value}). */
    @Parameter
    Map<String, String> options;

    /** Modelina models (D29). */
    @Parameter
    Models models;

    /** Add the generated sources to the project's compile (and test) source roots. */
    @Parameter(property = "asyncapi.addCompileSourceRoot", defaultValue = "true")
    boolean addCompileSourceRoot;

    @Override
    public void execute() throws MojoExecutionException, MojoFailureException {
        if (skip) {
            getLog().info("asyncapi: skipped");
            return;
        }
        File stamp = stampFile();
        String fingerprint = fingerprint();
        if (fingerprint != null && outputDirectory.isDirectory() && stamp.isFile() && fingerprint.equals(read(stamp))) {
            getLog().info("asyncapi: " + inputSpec + " unchanged, skipping generation (delete " + stamp + " to force)");
        } else {
            Thread thread = Thread.currentThread();
            ClassLoader previous = thread.getContextClassLoader();
            // classpath: sets and inputs resolve against the plugin class path (plugin <dependencies>)
            thread.setContextClassLoader(getClass().getClassLoader());
            try {
                BlockingAsyncApiGeneration generation = new BlockingAsyncApiGeneration(project.getBasedir().getAbsolutePath());
                Set<String> logged = new HashSet<>();
                for (GenerationReport report : generate(generation)) {
                    report.getWarnings().stream().filter(logged::add).forEach(w -> getLog().warn("asyncapi: " + w));
                    getLog().info("asyncapi: " + report.getFiles().size() + " file(s) in " + report.getOutputDirectory());
                }
            } catch (GenerationException e) {
                throw new MojoFailureException("asyncapi " + goal() + " failed (" + e.getCode() + "): " + e.getMessage(), e);
            } catch (IllegalArgumentException e) {
                throw new MojoFailureException("asyncapi " + goal() + ": " + e.getMessage(), e);
            } catch (RuntimeException e) {
                throw new MojoExecutionException("asyncapi " + goal() + " failed: " + e, e);
            } finally {
                thread.setContextClassLoader(previous);
            }
            if (fingerprint != null) write(stamp, fingerprint);
            else if (stamp.isFile()) stamp.delete();
        }
        if (addCompileSourceRoot) addSourceRoots();
    }

    /** Goal name (messages, stamp file). */
    abstract String goal();

    /** Runs the generation(s) of the goal. */
    abstract List<GenerationReport> generate(BlockingAsyncApiGeneration generation) throws GenerationException;

    /** Goal-specific configuration entries for the fingerprint. */
    abstract Map<String, Object> goalConfig();

    /** Adds the goal's source roots. */
    abstract void addSourceRoots();

    /** {@code null} for inputs that always regenerate (classpath:, jar:, URLs) or a missing file. */
    String fingerprint() throws MojoExecutionException {
        if (!Requests.isLocalFile(inputSpec)) return null;
        File input = new File(inputSpec);
        if (!input.isAbsolute()) input = new File(project.getBasedir(), inputSpec);
        if (!input.isFile()) return null;
        Map<String, Object> config = new LinkedHashMap<>();
        config.put("goal", goal());
        config.put("inputSpec", inputSpec);
        config.put("outputDirectory", outputDirectory.getAbsolutePath());
        config.put("forceWrite", forceWrite);
        config.put("noOverwrite", noOverwrite);
        config.put("options", options == null ? Map.of() : options);
        config.put("models", models);
        config.put("pluginVersion", pluginVersion());
        config.putAll(goalConfig());
        try {
            return Requests.fingerprint(Files.readAllBytes(input.toPath()), config);
        } catch (IOException e) {
            throw new MojoExecutionException("asyncapi: cannot read " + input, e);
        }
    }

    File stampFile() {
        String execution = mojoExecution == null ? "default" : mojoExecution.getExecutionId();
        return new File(project.getBuild().getDirectory(), "asyncapi-maven-plugin/" + goal() + "-" + execution + ".sha256");
    }

    void addCompileRoot(File dir) {
        if (dir.isDirectory()) project.addCompileSourceRoot(dir.getAbsolutePath());
    }

    void addTestRoot(File dir) {
        if (dir.isDirectory()) project.addTestCompileSourceRoot(dir.getAbsolutePath());
    }

    private String pluginVersion() {
        Package p = getClass().getPackage();
        return p == null ? "" : String.valueOf(p.getImplementationVersion());
    }

    private static String read(File file) {
        try {
            return Files.readString(file.toPath(), StandardCharsets.UTF_8).trim();
        } catch (IOException e) {
            return "";
        }
    }

    private void write(File file, String text) {
        try {
            Files.createDirectories(file.toPath().getParent());
            Files.writeString(file.toPath(), text, StandardCharsets.UTF_8);
        } catch (IOException e) {
            getLog().warn("asyncapi: cannot write " + file + ": " + e.getMessage());
        }
    }
}
