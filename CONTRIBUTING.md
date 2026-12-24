# Contributing

For people and coding agents alike. Commands are for a POSIX shell; on Windows use Git Bash.

## Set up

| tool | version | needed for |
|---|---|---|
| JDK | 17 or newer (`.sdkmanrc` pins the one we use: `sdk env install`) | everything |
| Node.js | 18 or newer; 24.11 or newer to regenerate the CLI and markdown goldens | JS tests, npm packages |
| Maven | 3.9 | integration test of the Maven plugin (skipped if `mvn` is not on PATH) and the playgrounds |
| Docker | any | running the playgrounds, Linux native executable |

Gradle comes with the repository, and every dependency is on Maven Central: no other checkout or credentials needed.

```bash
git clone https://github.com/asyncapi/asyncapi-tools-kmp.git && cd asyncapi-tools-kmp
./gradlew :asyncapi-parser:jvmTest        # a few minutes the first time: checks that the setup works
```

## Build and test

`./gradlew build` is the check that counts: all modules, JVM and JS tests, Maven plugin integration test. From scratch it
took 29 minutes on an 8-core laptop; afterwards only what changed runs again. While working, narrow it:

```bash
./gradlew :asyncapi-generator:jvmTest --tests '*SpringTemplateSetTest*'   # one class
./gradlew :asyncapi-modelina:jvmTest :asyncapi-modelina:jsTest            # one module, both platforms
./gradlew build -PskipMavenIT                                             # without the real-Maven test
./gradlew koverHtmlReport                                                 # coverage
```

Common code is tested on both platforms: a green `jvmTest` alone does not prove a change.

| to try your change with | run |
|---|---|
| the CLI | `./gradlew :asyncapi-cli:shadowJar`, `java -jar asyncapi-cli/build/libs/asyncapi-cli-*-all.jar --help` |
| Maven | `./gradlew publishToMavenLocal`, then version `1.0.0-SNAPSHOT` |
| Node.js | `./gradlew :asyncapi-parser:npmPackage :asyncapi-cli:npmPackage`, then `npm install <module>/build/npm` |
| a Spring application with Kafka | [playground/spring](playground/spring), [playground/spring-avro](playground/spring-avro) |
| the native executable | [packaging](packaging) |

If a new dependency changes the JS lock file, run `./gradlew kotlinUpgradeYarnLock` and commit `kotlin-js-store/yarn.lock`.

## Where things go

| | |
|---|---|
| `asyncapi-*`, `handlebars-kmp` | the modules; what each one is: [README](README.md#modules) |
| `asyncapi-generator-templates/` | template sets that are not built in |
| `testing/oracle/` | goldens: output recorded from the original JavaScript tools, and the scripts that record it |
| `docs/guides/` | manuals for users |
| `docs/decisions.md` | why things are the way they are (D1, D2...); binding, and cited in the code |
| `docs/porting/` | working notes of the port |
| `gradle/build-logic/` | Gradle conventions shared by the modules |
| `packaging/` | native executables and package managers |

## Rules

- Shared code lives in `commonMain`: no `java.*`, and regular expressions that behave the same on Java and JavaScript.
- A document can be cyclic. Do not call `equals`, `hashCode` or `toString` on its nodes, nor use them as map keys.
- Public API must read well from Java too (`@JvmOverloads`, builders).
- Bugs of the original tools are fixed, not copied: mark `// QUIRK Qn (fixed)` and add a row in
  [upstream-quirks.md](docs/porting/upstream-quirks.md). Never edit a golden by hand or add an exception to make it pass.
- Porting tasks follow the workflow in [CLAUDE.md](CLAUDE.md).

## Goldens

You need this only to add a case or after changing a pinned version. Recording needs network access:

```bash
sh docs/porting/tools/fetch-upstream.sh             # original sources at their pinned versions, into .upstream/
cd testing/oracle && npm ci && npm run build-modelina
npm run goldens -- <filter>                         # cases/<group>/<name>.json -> goldens/<group>/<name>.json
```

Paths inside cases and goldens are relative to `testing/`. The CLI, parser, markdown and sampler goldens have their own
scripts: [testing/oracle](testing/oracle/README.md). Without `.upstream/` the build still works; only the mustache
specification suite of `handlebars-kmp` is skipped.

## Pull requests

The title is a [conventional commit](https://www.conventionalcommits.org): `feat:` and `fix:` trigger a release when
merged, `docs:`, `build:`, `test:`, `refactor:` and `chore:` do not; `!` marks a breaking change. One topic per pull
request; it is squashed. Releases: [RELEASING.md](RELEASING.md).
