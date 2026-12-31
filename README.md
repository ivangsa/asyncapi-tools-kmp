# asyncapi-tools-kmp

> Branch `lang/blood`: `main` plus models for Blood. Read [docs/blood/README.md](docs/blood/README.md).

The AsyncAPI tools (parser, validator, Modelina, generators, CLI) as one Kotlin Multiplatform codebase, for the JVM, for
Node.js and as native executables. Context: [asyncapi/community#3664](https://github.com/asyncapi/community/issues/3664).

> Not released yet: nothing is on Maven Central, npm or the package managers. Until then, build it from source; each
> guide says how.

```bash
./gradlew :asyncapi-cli:shadowJar
alias asyncapi='java -jar '$PWD'/asyncapi-cli/build/libs/asyncapi-cli-1.0.0-SNAPSHOT-all.jar'

asyncapi validate asyncapi.yml
asyncapi generate models java asyncapi.yml -o out/models --packageName com.example
asyncapi generate fromTemplate asyncapi.yml html -o out/docs
```

## Guides

| I want to | |
|---|---|
| use the command line | [CLI](docs/guides/cli.md) |
| generate code in my build | [Maven](docs/guides/maven.md), [Gradle](docs/guides/gradle.md) |
| generate Spring Kafka or Spring Cloud Stream code | [Spring template set](asyncapi-generator-templates/spring/README.md) |
| call it from my program | [Java and Kotlin](docs/guides/java-kotlin.md), [Node.js](docs/guides/nodejs.md) |
| write my own templates | [template sets](docs/guides/template-sets.md) |
| generate Blood models | [Blood](docs/guides/blood.md) |
| contribute | [CONTRIBUTING.md](CONTRIBUTING.md) |

Coding agents start at [AGENTS.md](AGENTS.md).

## Modules

| Module | Maven (`com.asyncapi.kmp:`) | npm | What |
|---|---|---|---|
| [asyncapi-parser](asyncapi-parser) | `asyncapi-parser` | `@asyncapi/parser-kmp` | AsyncAPI 2.x/3.x parser, validation (parser-js parity) |
| [asyncapi-modelina](asyncapi-modelina) | `asyncapi-modelina` | - | Modelina port: models for every upstream language, and Blood |
| [asyncapi-engine](asyncapi-engine) | `asyncapi-engine` | - | orchestration (input, generation steps, platform I/O) + generation API (D43) |
| [asyncapi-cli](asyncapi-cli) | `asyncapi-cli` (+ `-all.jar`) | `@asyncapi/cli-kmp` | `asyncapi` CLI (`@asyncapi/cli` 6.3.1 commands) over the engine |
| [handlebars-kmp](handlebars-kmp) | `handlebars-kmp` | - | Handlebars.js port (D37) |
| [asyncapi-tools](asyncapi-tools) | `asyncapi-tools` | - | optimize (`@asyncapi/optimizer`), diff (`@asyncapi/diff`) |
| [asyncapi-generator](asyncapi-generator) | `asyncapi-generator` | - | template-set generator (D34–D40), built-in `markdown` set |
| [asyncapi-generator-html](asyncapi-generator-html) | `asyncapi-generator-html` | - | built-in `html` set (D39; ~3 MB react-component bundle) |
| [asyncapi-maven-plugin](asyncapi-maven-plugin) | `asyncapi-maven-plugin` | - | Maven goals `models`, `generate` |
| [asyncapi-generator-templates](asyncapi-generator-templates) | - | - | template sets as plain files ([spring](asyncapi-generator-templates/spring): Spring Kafka / Spring Cloud Stream flavors) |
| [playground](playground) | - | - | end-to-end examples per stack ([spring](playground/spring), [spring-avro](playground/spring-avro)), not in the Gradle build |

`asyncapi-modelina` does not depend on `asyncapi-parser`: both share the resolved document as plain maps
([contract](docs/map-contract.md)). `asyncapi-engine` puts parser, Modelina and generators together; the CLI and the Maven
plugin are thin layers over it (D43).

## Layout

```
<module>/                       see the table above; <module>/gradle.properties = POM metadata
asyncapi-generator-templates/   template sets (not built-in): spring (spring-kafka, spring-cloud-stream flavors)
playground/<stack>/             end-to-end examples (spring: plain Maven project), not in the Gradle build
testing/oracle/                 goldens recorded from the original JavaScript tools, and the harness that records them
docs/                           guides, decisions, contracts; docs/porting = working notes of the port
packaging/                      native executables and package manager manifests
gradle/build-logic/             Gradle convention plugins shared by the modules
gradle/libs.versions.toml       version catalog
gradle.properties               version of every module (one release train, RELEASING.md)
```

## License

[Apache-2.0](LICENSE)
