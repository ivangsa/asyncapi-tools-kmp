// Maven plugin built with Gradle: Java mojos + descriptor (org.gradlex.maven-plugin-development), published by
// asyncapi.publish with packaging `maven-plugin`.
plugins {
    `java-library`
    id("org.gradlex.maven-plugin-development")
    id("asyncapi.publish")
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

// Mojos live in this project only; project dependencies (KMP modules) have no Java source sets to scan.
tasks.named<org.gradlex.maven.plugin.development.task.GenerateMavenPluginDescriptorTask>("generateMavenPluginDescriptor") {
    upstreamProjects.empty()
}

// Maven resolves the plugin through its POM only: point project dependencies (KMP modules) at their JVM artifact
// (`asyncapi-cli` → `asyncapi-cli-jvm`); the KMP root artifact carries no classes.
mavenPublishing {
    pom {
        packaging = "maven-plugin"
        withXml {
            val dependencies = asElement().getElementsByTagName("dependency")
            for (i in 0 until dependencies.length) {
                val dependency = dependencies.item(i) as org.w3c.dom.Element
                val group = dependency.getElementsByTagName("groupId").item(0)?.textContent
                val artifact = dependency.getElementsByTagName("artifactId").item(0) ?: continue
                if (group == project.group.toString() && !artifact.textContent.endsWith("-jvm")) {
                    artifact.textContent = artifact.textContent + "-jvm"
                }
            }
        }
    }
}
