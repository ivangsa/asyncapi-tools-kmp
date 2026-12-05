// Does NOT depend on asyncapi-parser: consumes the resolved map-of-maps contract.
plugins {
    id("asyncapi.kmp-library")
}

kotlin {
    sourceSets {
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}
