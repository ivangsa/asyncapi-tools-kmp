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
        mavenLocal()
    }
}

rootProject.name = "asyncapi-tools-kmp"

include(
    ":asyncapi-parser",
    ":asyncapi-modelina",
    ":asyncapi-cli",
    ":js-interpreter-kmp",
    ":handlebars-kmp",
    ":asyncapi-tools",
    ":asyncapi-generator",
    ":asyncapi-generator-html",
)
