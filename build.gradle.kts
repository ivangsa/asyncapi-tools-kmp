// Root project: no code. All modules share one version (root gradle.properties, RELEASING.md).
// Shared build logic lives in gradle/build-logic/ (convention plugins).

// `./gradlew setVersion -PnewVersion=1.2.3`: writes the version into gradle.properties and the jbang catalog
// (fat jar asset of the GitHub release). Run by .github/workflows/version-bump.yml after a release.
tasks.register("setVersion") {
    group = "release"
    description = "Sets the version of every module (-PnewVersion=<version>) and the jbang catalog jar URL."
    val newVersion = providers.gradleProperty("newVersion")
    val properties = layout.projectDirectory.file("gradle.properties").asFile
    val catalog = layout.projectDirectory.file("jbang-catalog.json").asFile
    doLast {
        val v = newVersion.orNull?.removePrefix("v") ?: throw GradleException("Missing -PnewVersion=<version>")
        if (!Regex("""\d+\.\d+\.\d+(-[0-9A-Za-z.-]+)?""").matches(v)) throw GradleException("Not a semver version: $v")
        properties.writeText(properties.readText().replace(Regex("(?m)^version=.*$"), "version=$v"))
        catalog.writeText(
            catalog.readText().replace(
                Regex("""releases/download/[^"]*/asyncapi-cli-[^"/]*-all\.jar"""),
                "releases/download/v$v/asyncapi-cli-$v-all.jar",
            ),
        )
        logger.lifecycle("version=$v")
    }
}
