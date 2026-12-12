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
