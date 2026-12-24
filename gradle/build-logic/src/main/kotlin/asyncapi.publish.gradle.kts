// Convention for publishing a library to Maven Central with its own version.
// Version: root gradle.properties (one for all modules). Each module sets POM_NAME, POM_DESCRIPTION.
plugins {
    id("com.vanniktech.maven.publish")
}

val hasSigningCredentials = sequenceOf(
    "signingInMemoryKey",
    "signingKey",
    "signing.secretKeyRingFile",
).any { !providers.gradleProperty(it).orNull.isNullOrBlank() }

// Local staging repository: the release build publishes here with NO credentials
// (publishAllPublicationsToLocalStagingRepository); a separate privileged job
// signs and uploads to the Central Portal without running Gradle code.
publishing {
    repositories {
        maven {
            name = "localStaging"
            url = uri(layout.buildDirectory.dir("staging-deploy"))
        }
        // asyncapi-maven-plugin integration test: every module in one repository
        maven {
            name = "integrationTest"
            url = uri(rootProject.layout.buildDirectory.dir("it-repo"))
        }
    }
}

mavenPublishing {
    publishToMavenCentral()
    if (hasSigningCredentials) signAllPublications()
    pom {
        name.set(providers.gradleProperty("POM_NAME"))
        description.set(providers.gradleProperty("POM_DESCRIPTION"))
        url.set("https://github.com/asyncapi/asyncapi-tools-kmp")
        licenses {
            license {
                name.set("Apache License, Version 2.0")
                url.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
            }
        }
        developers {
            developer {
                id.set("asyncapi")
                name.set("AsyncAPI Initiative")
                url.set("https://www.asyncapi.com")
            }
        }
        scm {
            connection.set("scm:git:git://github.com/asyncapi/asyncapi-tools-kmp.git")
            developerConnection.set("scm:git:ssh://github.com/asyncapi/asyncapi-tools-kmp.git")
            url.set("https://github.com/asyncapi/asyncapi-tools-kmp")
        }
    }
}
