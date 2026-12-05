# asyncapi-tools-kmp

AsyncAPI tooling for Kotlin Multiplatform. One Kotlin codebase for JVM (Java/Kotlin), Node.js (KMP JS) and, later, native shared libraries for .NET and Python.

Context: [asyncapi/community#3664](https://github.com/asyncapi/community/issues/3664).

| Module | Artifact | npm | Status |
|---|---|---|---|
| [asyncapi-parser](asyncapi-parser) | `com.asyncapi.kmp:asyncapi-parser` | `@asyncapi/parser-kmp` | imported from `ZenWave360/asyncapi-parser-kmp` (history kept) |
| [asyncapi-modelina](asyncapi-modelina) | `com.asyncapi.kmp:asyncapi-modelina` | `@asyncapi/modelina-kmp` | skeleton |
| [asyncapi-cli](asyncapi-cli) | `com.asyncapi.kmp:asyncapi-cli` | `@asyncapi/cli-kmp` | skeleton |

Rules:
- `asyncapi-modelina` does not depend on `asyncapi-parser`. Both share the resolved map-of-maps contract.
- `asyncapi-cli` orchestrates parser + modelina.

## Layout

```
build-logic/              convention plugins: asyncapi.kmp-library, asyncapi.publish
gradle/libs.versions.toml shared version catalog
<module>/gradle.properties  module version + POM metadata
<module>/release-notes/   per-module release notes
```

## Build

JDK 17+ (see `.sdkmanrc`), Node.js 18+. Gradle 9.9, Kotlin 2.5.

```bash
./gradlew build                      # all modules
./gradlew :asyncapi-parser:jvmTest   # one module
```

Versioning and releases: [RELEASING.md](RELEASING.md).

## License

[Apache-2.0](LICENSE)
