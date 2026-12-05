plugins {
    id("asyncapi.kmp-library")
    id("asyncapi.publish")
}

kotlin {
    js(IR) {
        binaries.executable()
        compilations["main"].packageJson {
            customField("name", "@asyncapi/parser-kmp")
            customField("description", "AsyncAPI Parser for Kotlin Multiplatform")
            customField("license", "Apache-2.0")
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(libs.json.schema.ref.parser.kmp)
            implementation(libs.kotlinx.coroutines.core)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}
