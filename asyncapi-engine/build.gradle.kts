// Orchestration behind the CLI, build plugins and native bindings (D43): input resolution, generation steps,
// platform I/O and the library API. No command line (asyncapi-cli).
plugins {
    id("asyncapi.kmp-library")
    id("asyncapi.publish")
}

kotlin {
    js(IR) {
        nodejs()
    }
    sourceSets {
        all { languageSettings.optIn("com.asyncapi.kmp.engine.InternalEngineApi") }
        commonMain.dependencies {
            api(project(":asyncapi-parser"))
            api(project(":asyncapi-modelina"))
            api(project(":asyncapi-generator"))
            // built-in `html` set (G.011): bundle + embed helpers
            implementation(project(":asyncapi-generator-html"))
            // loaders/auth types for input resolution (D30); context/auth JSON files
            implementation(libs.json.schema.ref.parser.kmp)
            implementation(libs.kotlinx.serialization.json)
        }
        jvmMain.dependencies {
            // blocking facade of the generation API (Maven plugin)
            implementation(libs.kotlinx.coroutines.core)
        }
    }
}
