pluginManagement {
    includeBuild("build-logic")
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositories {
        mavenCentral()
        // js-interpreter-kmp (D42) is published only here for now; JSRP releases are mirrored too.
        maven("https://www.zenwave360.io/maven-releases/") {
            name = "zenwaveReleases"
            mavenContent { releasesOnly(); includeGroupByRegex("io\\.zenwave360(\\..*)?") }
        }
        maven("https://www.zenwave360.io/maven-snapshots/") {
            name = "zenwaveSnapshots"
            mavenContent { snapshotsOnly(); includeGroupByRegex("io\\.zenwave360(\\..*)?") }
        }
        mavenLocal()
    }
}

rootProject.name = "asyncapi-tools-kmp"

// Kotlin/Native (-Pnative=true): JSRP and js-interpreter have no published native artifacts, so they are
// built from source checkouts. Default location: siblings of this repo; override with `siblingsDir`
// (-P, ~/.gradle/gradle.properties or the gitignored local.properties).
if (providers.gradleProperty("native").orNull.toBoolean()) {
    val localProperties = java.util.Properties().apply {
        file("local.properties").takeIf { it.isFile }?.reader()?.use { load(it) }
    }
    val siblingsDir = providers.gradleProperty("siblingsDir").orNull ?: localProperties.getProperty("siblingsDir") ?: ".."
    for (repo in listOf("json-schema-ref-parser-kmp", "js-interpreter-kmp")) {
        val dir = file(siblingsDir).resolve(repo)
        require(dir.resolve("settings.gradle.kts").isFile) { "-Pnative needs a $repo checkout at $dir: clone it or set siblingsDir" }
        includeBuild(dir)
    }
}

include(
    ":asyncapi-parser",
    ":asyncapi-modelina",
    ":asyncapi-engine",
    ":asyncapi-cli",
    ":handlebars-kmp",
    ":asyncapi-tools",
    ":asyncapi-generator",
    ":asyncapi-generator-html",
    ":asyncapi-maven-plugin",
)
