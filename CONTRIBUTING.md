# Contributing to asyncapi-tools-kmp

## Building Locally

### Prerequisites

- JDK 17 or higher
- Node.js 18 or higher
- `json-schema-ref-parser-kmp` >= `0.9.24`.

### Build Commands

```bash
# Clean and build everything
./gradlew clean build

# Run JVM tests
./gradlew :asyncapi-parser:jvmTest

# Run JS tests
./gradlew :asyncapi-parser:jsTest

# Run tests with coverage reports
./gradlew build koverHtmlReport koverLog

# Print coverage in the console
./gradlew koverPrintCoverage

# Publish to Maven Local
./gradlew clean publishToMavenLocal
```

## Release Process

See [RELEASING.md](RELEASING.md).
