// Fat jar of a KMP JVM application (D.001, D26): `:<module>:shadowJar` → `build/libs/<module>-<version>-all.jar`.
// The module sets `fatJar.mainClass`. Service files are merged (e.g. mordant picks its terminal backend via ServiceLoader).
import com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar

plugins {
    id("com.gradleup.shadow")
}

interface FatJarExtension {
    val mainClass: Property<String>
}

val fatJar = extensions.create<FatJarExtension>("fatJar")

tasks.named<ShadowJar>("shadowJar") {
    archiveBaseName.set(project.name)
    archiveClassifier.set("all")
    // Enable-Native-Access: no JDK 24+ warning for JNA (terminal detection of mordant)
    manifest { attributes("Main-Class" to fatJar.mainClass, "Enable-Native-Access" to "ALL-UNNAMED") }
    mergeServiceFiles()
}
