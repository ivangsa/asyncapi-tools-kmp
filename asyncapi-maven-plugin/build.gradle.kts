// Maven plugin (goals `models`, `generate`) over the asyncapi-engine generation API (`com.asyncapi.kmp.engine.api`).
// Mojos are Java: the descriptor generator scans Java classes only.
plugins {
    id("asyncapi.maven-plugin")
}

group = "com.asyncapi.kmp"

dependencies {
    implementation(project(":asyncapi-engine"))
    // provided by Maven at runtime
    compileOnly(libs.maven.plugin.api)
    compileOnly(libs.maven.core)
    compileOnly(libs.maven.plugin.annotations)

    testCompileOnly(libs.maven.plugin.annotations)
    testImplementation(libs.maven.plugin.api)
    testImplementation(libs.maven.core)
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

mavenPlugin {
    name.set("AsyncAPI Maven Plugin")
    description.set(providers.gradleProperty("POM_DESCRIPTION"))
    goalPrefix.set("asyncapi")
}

tasks.test {
    useJUnitPlatform()
}

// Integration test with a real `mvn` (skipped when `mvn` is not on PATH or with -PskipMavenIT): every module is
// published to <root>/build/it-repo, then src/it/sample runs `models` + `generate` (built-in markdown set), with its own
// local repository (build/it-m2): never reads or writes ~/.m2.
val itRepo = rootProject.layout.buildDirectory.dir("it-repo")
val itLocalRepo = layout.buildDirectory.dir("it-m2")
val mvnExecutable: String? = run {
    val windows = System.getProperty("os.name").startsWith("Windows", ignoreCase = true)
    val names = if (windows) listOf("mvn.cmd", "mvn.bat") else listOf("mvn")
    System.getenv("PATH").orEmpty().split(File.pathSeparator).asSequence()
        .flatMap { dir -> names.asSequence().map { File(dir, it) } }
        .firstOrNull { it.isFile }?.absolutePath
}

val mavenIntegrationTest by tasks.registering {
    group = "verification"
    description = "Runs src/it/sample with mvn against the plugin published to build/it-repo."
    val skip = providers.gradleProperty("skipMavenIT").isPresent || mvnExecutable == null
    onlyIf("mvn on PATH and no -PskipMavenIT") { !skip }
    if (!skip) {
        dependsOn(rootProject.allprojects.map { p -> p.tasks.matching { it.name == "publishAllPublicationsToIntegrationTestRepository" } })
    }
    val sample = layout.projectDirectory.dir("src/it/sample")
    val work = layout.buildDirectory.dir("it/sample")
    val pluginVersion = version.toString()
    val localRepo = itLocalRepo
    inputs.dir(sample)
    inputs.files(tasks.named("jar"), configurations.named("runtimeClasspath"))
    outputs.dir(work)
    doLast {
        val dir = work.get().asFile
        dir.deleteRecursively()
        sample.asFile.copyRecursively(dir)
        val pom = dir.resolve("pom.xml")
        pom.writeText(
            pom.readText().replace("@PLUGIN_VERSION@", pluginVersion).replace("@IT_REPO@", itRepo.get().asFile.toURI().toString()),
        )
        fun mvn(vararg args: String): String {
            val process = ProcessBuilder(listOf(mvnExecutable!!, "-B", "-ntp", "-U", "-Dmaven.repo.local=${localRepo.get().asFile.absolutePath}") + args).directory(dir).redirectErrorStream(true).start()
            val out = process.inputStream.bufferedReader().readText()
            if (process.waitFor() != 0) throw GradleException("mvn ${args.joinToString(" ")} failed:\n$out")
            return out
        }
        mvn("compile")
        fun check(path: String) {
            if (!dir.resolve(path).isFile) throw GradleException("missing $path")
        }
        check("target/generated-sources/asyncapi-models/UserSignedUp.java")
        check("target/classes/com/example/model/UserSignedUp.class")
        check("target/generated-docs/asyncapi.md")
        val second = mvn("compile")
        if ("unchanged, skipping generation" !in second) throw GradleException("second run regenerated:\n$second")
    }
}

tasks.named("check") { dependsOn(mavenIntegrationTest) }
