plugins {
    id("asyncapi.kmp-library")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(project(":asyncapi-parser"))
            implementation(project(":asyncapi-modelina"))
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}
