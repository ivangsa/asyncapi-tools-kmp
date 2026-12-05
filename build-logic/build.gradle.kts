plugins {
    `kotlin-dsl`
}

dependencies {
    implementation(libs.kotlin.gradle.plugin)
    implementation(libs.vanniktech.maven.publish.plugin)
    implementation(libs.kotlinx.kover.plugin)
}
