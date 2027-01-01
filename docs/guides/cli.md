# Command line

One CLI, several packages. Pick the one that fits the machine; commands, flags and exit codes are the same.

| you have | install / run |
|---|---|
| nothing | native executable: archive for your platform from the [releases](https://github.com/asyncapi/asyncapi-tools-kmp/releases), or a [package manager](../distribution.md) once published |
| Node.js 18+ | `npx @asyncapi/cli-kmp <command>` or `npm i -g @asyncapi/cli-kmp` |
| Java 17+ | `jbang asyncapi@asyncapi/asyncapi-tools-kmp <command>` or `java -jar asyncapi-cli-<version>-all.jar <command>` |
| this repository | `./gradlew :asyncapi-cli:shadowJar`, then `java -jar asyncapi-cli/build/libs/asyncapi-cli-*-all.jar <command>` |

Until the first release only the last row works. Below, `asyncapi` stands for any of them.

## Commands

| command | |
|---|---|
| `validate <file>` | check a document against its AsyncAPI version |
| `generate models <language> <file>` | data classes for 12 languages |
| `generate fromTemplate <file> <set>` | code or documentation from a [template set](template-sets.md) |
| `bundle <files>` | one document out of several, external `$ref`s inlined |
| `diff <old> <new>` | changes between two versions, breaking or not |
| `optimize`, `format`, `pretty` | clean up, convert YAML/JSON, indent |
| `new file`, `new template` | starting points |
| `config context`, `config auth` | short names for documents, credentials for remote `$ref`s |

`asyncapi <command> --help` lists every flag. `<file>` is a path, an `https://` URL, a context name, or `-` for stdin.
`convert`, `studio` and `start` are not part of this CLI: use `npx @asyncapi/cli`.

## Validate

```bash
asyncapi validate asyncapi.yml
asyncapi validate asyncapi.yml --diagnostics-format json --save-output report.json   # for CI
asyncapi validate asyncapi.yml --fail-severity warn                                  # warnings fail too
```

## Models

```bash
asyncapi generate models java asyncapi.yml -o src/generated --packageName com.example.model
asyncapi generate models typescript asyncapi.yml                    # no -o: printed
asyncapi generate models java asyncapi.yml -o out --packageName com.example.model \
  --preset jackson --option collectionType=List
```

Languages: `typescript`, `javascript`, `java`, `kotlin`, `scala`, `csharp`, `cplusplus`, `golang`, `python`, `rust`, `php`,
`dart`. `--packageName` is required for Go, Java, Kotlin, Python, Dart and Scala; `--namespace` for C#, C++ and PHP.
`--config <file>` keeps presets and options in a YAML or JSON file.

Avro payloads get no model: generate those classes with the Avro tooling of your language. `processor: { avro: true }`
in the `--config` file generates them here instead.

Warnings about the models go to stderr, or to `warnings` with `--json`. They do not change the exit code.

## Code and documentation

```bash
asyncapi generate fromTemplate asyncapi.yml markdown -o docs
asyncapi generate fromTemplate asyncapi.yml html -o site -p singleFile=true

# Spring producers, consumers and models; see asyncapi-generator-templates/spring
asyncapi generate fromTemplate asyncapi.yml \
  'git+https://github.com/asyncapi/asyncapi-tools-kmp.git#main:asyncapi-generator-templates/spring' \
  --trust-template-scripts -o out \
  -p role=provider -p producerApiPackage=com.example.events -p modelPackage=com.example.events.model
```

- A set is a built-in name (`markdown`, `html`), a directory, a `.zip`, an `https://` zip or `git+https://<repo>.git#<ref>[:<folder>]`.
- `-p name=value` sets an option; `--config <file>` takes them from YAML or JSON.
- The output directory must be empty, or `--force-write` given. `--no-overwrite '<glob>'` keeps the files you edited.
- Remote sets are cached (`--no-cache` refreshes) and may run their JavaScript helpers only with `--trust-template-scripts`.

## Exit codes

`0` success. Anything else is a failure; `--json` prints the error as JSON with a stable `code`, e.g.
`ASYNCAPI_DOCUMENT_INVALID`. `diff` also fails on breaking changes unless `--no-error`.
