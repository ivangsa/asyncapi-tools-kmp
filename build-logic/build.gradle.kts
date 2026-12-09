plugins {
    `kotlin-dsl`
}

dependencies {
    implementation(libs.kotlin.gradle.plugin)
    implementation(libs.vanniktech.maven.publish.plugin)
    implementation(libs.kotlinx.kover.plugin)
    // fat jar of the CLI (D.001); same classloader as the Kotlin plugin
    implementation(libs.shadow.plugin)
}
