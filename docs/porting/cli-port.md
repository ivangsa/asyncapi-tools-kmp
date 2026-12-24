# CLI + generator port

Functional spec: `.upstream/cli` (v6.3.1, a7a7cb8), `.upstream/generator` (@asyncapi/generator 3.5.2, 8bbc5ee). See docs/decisions.md D24–D41.

## Scope

### CLI (D24, D25)
Upstream command names, positionals, exit-code ranges and `--json` envelope kept; flags may diverge (table below).

| Command | Phase | Notes |
|---|---|---|
| `generate models <lang> <file>` | C1 | D29 |
| `format`, `pretty` | C1 | |
| `config context add\|edit\|current\|list\|remove\|use\|init`, `config auth add` | C1 | same files as upstream (D30) |
| `config versions`, `config analytics` | C1 | analytics = no-op (D32) |
| `new file` | C1 | |
| `validate` | C2 | structural only (D28) |
| `bundle` | C3 | parser `bundle()` (D33) |
| `optimize`, `diff` | C4 | `asyncapi-tools` (D33); diff = upstream rules |
| `generate fromTemplate`, `new template` | G1 | D40 |
| `convert`, `start studio\|preview\|api`, `studio install`, `generate client` | out | D25 |

### Generator (D34–D39)
- Own SDK-generator framework (ZenWave model), no `@asyncapi/generator` compatibility; AsyncAPI 3.x only.
- Template sets = text (Handlebars) + manifest, loaded at runtime; optional JS script helpers.
- Built-in sets: `markdown` (oracle: markdown-template 2.0.0), `html` (standalone react-component bundle).
- Not ported: java-template, java-spring-cloud-stream-template (scaffolds), baked-in websocket/kafka clients (experimental; Quarkus = scaffolds).

## Architecture

| Module | Content | Depends on |
|---|---|---|
| `js-interpreter-kmp` | external (D42): `io.zenwave360.js:js-interpreter-kmp`, port of karate-js (D38) | – |
| `handlebars-kmp` | Handlebars 4.x engine (D37) | – (JS helpers adapter in generator) |
| `asyncapi-parser` (+) | JSONPath (D35), `validate()` (D28), `bundle()` (D33) | JSRP, json-schema-validator-objects |
| `asyncapi-modelina` (+) | declarative config + preset registry (D29) | |
| `asyncapi-tools` | optimize, diff (D33) | parser |
| `asyncapi-generator` | manifest, slot walker, semantic + built-in helpers, `sampleOf`, set loaders, built-in sets | parser, modelina, handlebars-kmp, js-interpreter-kmp |
| `asyncapi-cli` | clikt commands, errors/exit codes, `--json`, I/O, distribution | all of the above |

- C.014 optimize: map contract (not parser-js `AsyncAPIDocument`); report paths are lodash-style from JSON-pointer segments; YAML via a copy of cli `YamlEmitter` + JSON via a copy of `JsonText` (no tools→cli dependency). Q400–Q404.
- groupId `com.asyncapi.kmp`, packages `com.asyncapi.kmp.<module>` (D41). `js-interpreter-kmp`/`handlebars-kmp` stay AsyncAPI-free (extractable).
- All commonMain; platform code only for `main`, file system, HTTP (via JSRP loaders), resources.
- Runtime targets: JVM, Node.js (D23). Distribution: fat jar, GraalVM native-image, npm, Docker, jbang (D26).

### Generation flow (D34–D36)
1. Load set (built-in / dir / zip / https / git, cache) → parse + validate manifest, resolve options. Manifest keys: `name`, `description`, `asyncapi` (range), `options`, `handlebars` (`compat`, `ignoreStandalone`, `preventIndent`: handlebars.js compile options, default off; turn on to port handlebars.java templates: parent-scope lookup, standalone lines kept), `models`, `templates[]`.
2. Parse document (parser: dereference, traits, schema formats, parser ids); reject non-3.x or outside manifest `asyncapi` range.
3. Optional `models` → Modelina (D29) into the output.
4. Resolve `templates[].template` paths containing `{{` (rendered once with the options, no slot keys, e.g. `producer/{{flavor}}/Producer.java.hbs`; not a set file → `TEMPLATE_FILE_MISSING`, nothing rendered). Literal paths are checked at load.
5. Walk: role × action → producer/consumer, services by tag, filters → slots; per template: `when` → render `target` → render template → write (respect `overwrite`, `--no-overwrite`, `--force-write`).

### Errors (D24)
`ApplicationError(code, exitCode)`; ranges from upstream `src/errors/error-codes.ts`. `--json` → `{status, message, data, errors[{code, message}]}`.

## Flag mapping (upstream → KMP)

Every upstream command/flag of cli v6.3.1 (`src/apps/cli/commands/**`, `internal/flags/**`, `internal/args/**`, modelina-cli `ModelinaFlags`/`ModelinaArgs`, oclif config). Decision: **same** (name, short, values, semantics), **alias** (accepted, mapped to the KMP option), **added** (KMP only), **rejected** (clear error, never silently ignored), **no-op** (accepted, documented), **out** (command out of scope: error, D25/D40), **TBD (task)** (decided by that task, which updates the row).
State today (C.002, C.003): only the tree, `--json`, `--help`, `--version` and topic commands work; input resolution, context/auth stores and the `--proxyHost/--proxyPort` group exist for commands (`CliServices`, `InputService`, `ProxyOptions`); every other command is a stub (`not implemented yet (<task>)`, exit 1) or out of scope (exit 127, message with the alternative).

### Global

| Command | Upstream | KMP | Decision |
|---|---|---|---|
| all | `--json` | same envelope + key order; 2-space JSON for results/errors (oclif `logJson`), compact for unknown command (hook) | same |
| all | `-h, --help` | same (clikt help text) | same |
| root | `--version`, `--v` | prints `asyncapi-cli/<v>`, `asyncapi-parser/<v>`, `asyncapi-modelina/<v>` (D32) | same (output differs, D32) |
| root | `@file` argv expansion | none (clikt `@argfile` disabled, like oclif) | same |
| all with input | – | `-` = stdin (D30); relative `$ref`s resolve against cwd | added (C.003) |
| all with input | – | JVM: `classpath:<path>` (context class loader) and `jar:file:<jar\|zip>!/<path>` (relative to cwd); relative `$ref`s resolve against the URI (parser `ArchiveDocumentLoader`); Node: exit 30 "supported on the JVM only" | added |
| all with input | `--proxyHost`/`--proxyPort` (main doc only, `<input>+<proxy>` suffix, Q300) | same names, shared clikt group `ProxyOptions`; both or neither (else exit 42 `PROXY_CONFIGURATION_INVALID`, oclif `dependsOn` message); port must be 1–65535 (exit 42); flags win over env; + `HTTPS_PROXY`/`HTTP_PROXY`/`NO_PROXY` env (upper or lower case); every fetch incl. remote `$ref` (D30). JVM: JVM-wide `ProxySelector`, no proxy credentials; Node: only env proxies with `NODE_USE_ENV_PROXY=1`, else exit 42 (OQ22) | same (C.003) |
| all with input | auth (`~/.asyncapi/config.json`, `https` `$ref`s of `validate` only) | first matching entry → `Authorization: <authType> <token>` + headers, on every http(s) fetch incl. main document (D30); `**` fixed (Q301); no "No valid auth array" warning | same (C.003) |
| all with input | fallback to `asyncapi.{json,yml,yaml}` also when an explicit input fails | only without input (Q302) | same (C.003, fixed) |
| `autocomplete [shell]` (@oclif/plugin-autocomplete) | `-r, --refresh-cache` (no-op) | `[bash\|zsh\|fish]`, prints clikt completion script; no powershell | done (OQ30) |

### Commands

| Command | Upstream arg/flag | KMP | Decision |
|---|---|---|---|
| `bundle <files...>` (C.013) | `<files...>` (variadic) | same + `-` stdin, URL, context name (D30); empty → CLI_INPUT_REQUIRED | same (fixed) |
| | `-o, --output` | same; extension case-insensitive (Q332) | same (fixed) |
| | `-b, --base` | same | same |
| | `-d, --baseDir` | same; resolved against cwd; every path relative to it (Q336) | same (fixed) |
| | `-x, --xOrigin` | same | same |
| `config analytics` (C.004) | `-d, --disable`, `-e, --enable`, `-s, --status` | accepted and ignored, prints "no telemetry collected", exit 0, no file touched (D32); `--json` data `{enabled: false, changed: false}`; no `exclusive` check | no-op |
| `config auth add <pattern> <token>` (C.004) | `<pattern>`, `<token>` | same, same file (D30); `$VAR` token stored as given and resolved from the env on every fetch, unset → exit 54 `CONFIG_FILE_INVALID` (Q303) | same (fixed) |
| | `-a, --auth-type` | same | same |
| | `-h, --header` (multiple; `-h` is not help here) | same; value split at the first `=` only (Q304) | same (fixed) |
| `config context add <context-name> <spec-file-path>` (C.004) | args | same | same |
| | `-s, --set-current` | same | same |
| `config context current`, `list` (C.004) | – | same | same |
| `config context edit <context-name> <new-spec-file-path>` (C.004) | args | same | same |
| `config context init [context-file-path]` (C.004) | arg | same | same |
| `config context remove <context-name>`, `use <context-name>` (C.004) | arg | same | same |
| `config versions` (C.004) | – | cli/parser/modelina versions (D32); `--json` data `{cli, packages, repository, warnings}` (no `node`/`platform`) | same (output differs) |
| `convert [spec-file]` | `-o`, `-f, --format`, `-t, --target-version`, `-p, --perspective`, `--proxyHost`, `--proxyPort` | exit 127: use upstream CLI / `@asyncapi/converter` | out (D25) |
| `diff <old> <new>` (C.016) | `<old>`, `<new>` | same | same |
| | `-f, --format` json\|yaml\|yml\|md | same | same |
| | `-t, --type` breaking\|non-breaking\|unclassified\|all | same | same |
| | `--markdownSubtype` json\|yaml\|yml | same; inapplicable values go to stderr (Q344) | same (fixed) |
| | `-o, --overrides` | same; non-object JSON rejected (Q346) | same (fixed) |
| | `--no-error` | same | same |
| | `-w, --watch` | error: no watch mode | rejected |
| | `--[no-]log-diagnostics`, `--diagnostics-format`, `--fail-severity` | diagnostics structural only (D28); `--diagnostics-format` stylish\|json | same (values restricted) |
| | `-s, --save-output` | same; writes the diff (not diagnostics) | same |
| | `--proxyHost`, `--proxyPort` | same (D30) | same |
| `format [spec-file]` (C.007) | `[spec-file]` | same | same |
| | `-f, --format` yaml\|yml\|json (default json) | same; YAML written in block style (value equal, style free, D31) | same (YAML style differs) |
| | `-o, --output` | same | same |
| `generate client <language> [asyncapi]` | all `generate fromTemplate` flags | exit 127: use `generate fromTemplate <asyncapi> <set>` | out (D25, D40) |
| `generate fromTemplate [asyncapi] [template]` (G.007) | `[asyncapi]`, `[template]` (template = set: built-in/dir/zip/https/git, D36) | same positions | same |
| | – | JVM: set `classpath:<dir>` / `jar:file:<jar\|zip>!/<dir>`, read in place, trusted like local sets (`TemplateSetLocation` hook); Node: load error | added |
| | `-o, --output` | same | same |
| | `-p, --param` (multiple, `k=v`) | same | same |
| | `--force-write` | same | same |
| | `-n, --no-overwrite` (multiple, glob) | same | same |
| | `--proxyHost`, `--proxyPort` | same (D30) | same |
| | `-i, --install`, `--debug`, `-w, --watch`, `-d, --disable-hook`, `--map-base-url`, `--registry-url`, `--registry-auth`, `--registry-token` | npm/hook/watch features: exit 51 `CLI_FLAG_INVALID` with explanation (D40) | rejected |
| | `--no-interactive` | never interactive (missing document or set: exit 50 `CLI_ARGUMENT_REQUIRED`) | no-op |
| | – | `--config <yaml\|json>` template options (`-p` wins), `--trust-template-scripts` (remote `helpers/*.js` run only with it, else exit 21, G.012), `--no-cache` (D36, OQ28) | added |
| | `--registry-url`, `--registry-auth`, `--registry-token` | npm registry: error (D40) | rejected |
| | `-d, --disable-hook` (multiple) | no hooks: error (D40) | rejected |
| | `--map-base-url` | error (cli-port table) | rejected |
| | `--debug` | error (cli-port table) | rejected |
| | `-w, --watch` | error (cli-port table) | rejected |
| | `--no-interactive` | accepted, no-op (never prompts; G.007) | same |
| | – | `--trust-template-scripts` (D38, D40) | added |
| | – | `--no-cache` (D36, D40) | added |
| | – | `--config <yaml\|json>` (set options, D36) | added |
| `generate models <language> <file>` (C.006) | `<language>` typescript\|csharp\|golang\|java\|javascript\|dart\|python\|rust\|kotlin\|php\|cplusplus\|scala | same values; `go` accepted as `golang` | same |
| | `<file>` | same + `-` (D30) | same |
| | `-o, --output` (absent = stdout) | same; exact `stdout` prints, any other value is a directory | same |
| | `--packageName` | same; also required for python, dart, scala (upstream code, not only the flag description) | same |
| | `--namespace` | same; csharp/php `completeOptions.namespace`, cplusplus `options.namespace` | same |
| | `--tsModelType`, `--tsEnumType`, `--tsModuleSystem`, `--tsIncludeComments`, `--tsExportType`, `--tsMarshalling`, `--tsExampleInstance`, `--tsRawPropertyNames` | → preset/option config (D29). Booleans only turn the feature on | alias |
| | `--tsJsonBinPack` | rejected (D8, preset not ported) | rejected |
| | `--csharpAutoImplement`, `--csharpNewtonsoft`, `--csharpArrayType`, `--csharpHashcode`, `--csharpEqual`, `--csharpSystemJson` | → preset/option config (D29). Hash/equal use `hash`/`equal` (Q315) | alias |
| | `--goIncludeComments`, `--goIncludeTags` | → preset/option config (D29) | alias |
| | `--javaIncludeComments`, `--javaJackson`, `--javaConstraints`, `--javaArrayType` | → preset/option config (D29). `JAVA_COMMON_PRESET` is not forced | alias |
| | `--pyDantic` | → preset/option config (D29) | alias |
| | `--no-interactive` | never interactive (Q314) | no-op |
| | `--proxyHost`, `--proxyPort` | same (D30) | same |
| | `--[no-]log-diagnostics` | same names; default off (models flags) | same |
| | `--diagnostics-format` | `stylish\|json`; other values = error (Q321) | same (values restricted) |
| | `--fail-severity` error\|warn\|info\|hint | same. Invalid document → exit 10 (`DOCUMENT_PARSE_FAILED` / `ASYNCAPI_DOCUMENT_INVALID`), not validate's 11/12 split | same |
| | `-s, --save-output` | writes diagnostics (extension case-insensitive, Q325). Upstream models.ts registers the flag and never reads it | same |
| | – | `--config <yaml\|json>`, `--preset name[:k=v,...]` (repeatable), `--option k=v` (repeatable) (D29) | added |
| `new file` (C.008) | `-n, --file-name` | same (default `asyncapi.yaml`) | same |
| | `-e, --example` | same | same |
| | `-s, --studio`, `-y, --yes`, `-p, --port` | open/install Studio: error exit 51 `CLI_FLAG_INVALID` (Studio out, D25) | rejected |
| | `--no-tty` | never interactive: upstream's non-TTY path always applies (defaults), flag accepted | no-op |
| `new template` (G.007) | `-n, --name`, `-t, --template`, `-f, --file`, `--force-write` | scaffolds a text template set (D40): manifest, `templates/index.md.hbs`, `partials/`, `helpers/`; `-t` = manifest name (default: `-n`); `-f` copies the document as `asyncapi.yaml` (Q350); `--force-write` writes into an existing directory (Q351) | changed (not an npm React template) |
| `optimize [spec-file]` (C.016) | `[spec-file]` | same | same |
| | `-p, --optimization` (multiple) remove-components\|reuse-components\|move-duplicates-to-components\|move-all-to-components | same | same |
| | `-i, --ignore` (multiple) schema | same | same |
| | `-o, --output` terminal\|new-file\|overwrite | same; YAML re-emitted from the value | same (YAML style differs) |
| | `--no-tty` | never interactive: flag defaults always apply | no-op |
| | `--proxyHost`, `--proxyPort` | same (D30) | same |
| `pretty <spec-file>` (C.007) | `<spec-file>` | same + `-` (D30); in place only for file/context inputs, URL/stdin need `-o` (Q310) | same (fixed) |
| | `-o, --output` | same; YAML re-emitted from the value: comments dropped | same (comments differ) |
| `start api` | `-m, --mode`, `-p, --port` | exit 127 | out (D25) |
| `start preview <spec-file>` | `-p, --port`, `-b, --base`, `-d, --baseDir`, `-x, --xOrigin`, `-l, --suppressLogs`, `-y, --yes`, `-B, --noBrowser` | exit 127 | out (D25) |
| `start studio [spec-file]` | `-f, --file`, `-p, --port`, `--no-interactive`, `-y, --yes`, `-B, --noBrowser` | exit 127 | out (D25) |
| `studio install` | `-y, --yes` | exit 127 | out (D25) |
| `validate [spec-file]` (C.011) | `[spec-file]` | same + `-` (D30) | same |
| | `--[no-]log-diagnostics` | same | same |
| | `--diagnostics-format` (12 values, 5 fall back to stylish) | `stylish\|json`; other values = error (D28) | same (values restricted) |
| | `--fail-severity` error\|warn\|info\|hint | same | same |
| | `-s, --save-output` | same names; writes even with `--no-log-diagnostics` (Q324); extension case-insensitive (Q325) | same (bugs fixed) |
| | `--proxyHost`, `--proxyPort` | same (D30) | same |
| | `-w, --watch` | error: no watch mode (D28) | rejected |
| | `--score` | prints the score; `--json` `data.score` = upstream weights (Q326), `null` without a document (Q327 fixed) | same (OQ29) |
| | `--suppressWarnings` (multiple), `--suppressAllWarnings` | error: no semantic rules (D28) | rejected |

Group commands (`config`, `config auth`, `config context`, `generate`, `new`, `start`, `studio`, bare `asyncapi`) without a subcommand: help, exit 0; `--json` → `{topic, help, warnings: []}` like upstream (`config auth` has no upstream index command: treated as a topic).

### Errors and exit codes (C.002)
- `CliErrorCode` = upstream `error-codes.ts` (84 codes, same names/exit codes); `ApplicationError(code, message, details)`, exit code from code. Human output: stderr `<name>: <message>`; `--json`: envelope on stdout, `data` = details.
- clikt usage errors (upstream oclif parse errors → `mapError` regexes): missing argument/required option → 50 `CLI_ARGUMENT_REQUIRED`; unknown flag, unexpected argument → 51 `CLI_FLAG_INVALID`; bad value / missing option value → 51 `CLI_FLAG_VALUE_INVALID`; mutually exclusive → 52 `CLI_OPTIONS_CONFLICT`; unknown command (and unknown flag on the root, like oclif) → 127 `COMMAND_NOT_FOUND` with `data {command, suggestion}`; interrupted (Abort, SIGINT) → 130; anything else → 1 `INTERNAL_ERROR`.
- Library exceptions (parser, Modelina, I/O) are mapped by the task wiring them (typed, no message regexes, D20).
- Stubs: exit 1 `INTERNAL_ERROR` "not implemented yet (<task>)"; out-of-scope commands: exit 127 `COMMAND_NOT_FOUND` with the alternative.
- Run: `./gradlew :asyncapi-cli:jvmRun --args="..."`; Node: `node build/js/packages/asyncapi-tools-kmp-asyncapi-cli/kotlin/asyncapi-tools-kmp-asyncapi-cli.mjs ...` (after `:asyncapi-cli:jsProductionExecutableCompileSync`). Fat jar (D.001): `./gradlew :asyncapi-cli:shadowJar` → `java -jar asyncapi-cli/build/libs/asyncapi-cli-<v>-all.jar ...` (Java 17+); jbang: `jbang asyncapi@asyncapi/asyncapi-tools-kmp ...` (`jbang-catalog.json`, release asset). npm (D.003): `./gradlew :asyncapi-cli:npmPackage` → `asyncapi-cli/build/npm` (`npm pack` there; package `@asyncapi/cli-kmp`, bin `asyncapi`, Node >= 18).

## Modelina config (D29, C.005)

`com.asyncapi.kmp.modelina.config` (asyncapi-modelina, commonMain). Data only; `ModelinaConfig.fromMap(map)` decodes map-contract values and validates strictly (`ModelinaConfigException`, one `path: message` line per error, e.g. `presets[1].options.marshalling: expected boolean`). `ModelinaRunner.generate|generateToFiles(config, input[, dir])` (+ suspend `*ResolvingRefs`) runs it. Text parsing (YAML/JSON → map) is the CLI's job: asyncapi-modelina and asyncapi-parser expose no standalone YAML/JSON reader (the parser reads text only inside `AsyncApiParser.fromText`, via json-schema-ref-parser-kmp); C.006 must pick one (e.g. `RefParser.fromText(text).root`) and feed the plain map.

Top-level keys (all optional except `language`; unknown keys are errors):

| key | meaning |
|---|---|
| `language` | `typescript`, `csharp`, `go` (`golang` accepted), `java`, `javascript`, `dart`, `python`, `rust`, `kotlin`, `php`, `cplusplus`, `scala` |
| `options` | generator options of the language (table below); `indentation: {type: spaces\|tabs, size: int}` for all |
| `completeOptions` | complete-model options (table below). Absent = scattered models (`generate`); present, even `{}` = complete models. `generateToFiles` always renders complete models (defaults if absent) |
| `fileOptions` | `asPackage: bool` (Rust only: crate with `Cargo.toml`, `src/lib.rs`, models in `src/`) |
| `presets` | list; item = preset name or `{name, options}`; applied in order after the default preset |
| `processor` | `jsonSchema: {allowInheritance, ignoreAdditionalProperties, ignoreAdditionalItems, interpretSingleEnumAsConst, propertyNameForAdditionalProperties}`, `openapi: {includeComponentSchemas}`, `avro: bool` (opt-in, D22) |

Keys = Kotlin property names. Enum values match case-insensitively ignoring `-`/`_` (`indexedObject`, `indexed-object`). `null` = unset. Defaults = the `<Lang>Options()` data class defaults (decoded on top of the instance, so they cannot drift; tested).

| language | `options` (besides `indentation`) | `completeOptions` | presets (options) |
|---|---|---|---|
| typescript | `modelType` class\|interface, `enumType` enum\|union, `mapType` indexedObject\|map\|record, `moduleSystem` esm\|cjs, `useJavascriptReservedKeywords`, `rawPropertyNames` | `exportType` named\|default | `common` (`marshalling`, `example`), `description` |
| csharp | `collectionType` array\|list, `modelType` class\|record, `autoImplementedProperties`, `handleNullable` | `namespace` | `common` (`equal`, `hash`), `json-serializer`, `newtonsoft-serializer` (`enforceRequired`) |
| cplusplus | `namespace` | none | none |
| dart | none | `packageName` | `json-serializable` |
| go | `unionAnyModelName`, `unionDictModelName`, `unionArrModelName` | `packageName` | `common` (`addJsonTag`), `description` |
| java | `collectionType` list\|array, `modelType` class\|record, `useModelNameAsConstForDiscriminatorProperty`, `useOptionalForNullableProperties` | `packageName` | `common` (`equal`, `hashCode`, `classToString`, `marshalling`), `constraints` (`useJakarta`), `description`, `jackson` |
| javascript | `moduleSystem` esm\|cjs | none | `common` (`marshalling`, `example`) |
| kotlin | `collectionType` list\|array | `packageName` | `constraints` (`useJakarta`), `description` |
| php | none | `namespace`, `declareStrictTypes` | `description`, `json-serializable` |
| python | none | `packageName` | `data-class`, `attrs`, `json-serializer`, `pydantic` |
| rust | none | `supportFiles`, `package: {packageName, packageVersion, authors[], homepage, repository, license, description, edition, packageFeatures[json]}` | `common` (`implementDefault`, `implementNew`) |
| scala | `collectionType` list\|array | `packageName` | `description` |

**Preset naming (canonical)**: names are scoped by language; name = the Kotlin factory name without the language prefix and the `Preset` suffix, kebab-case (`csharpNewtonsoftSerializerPreset` → `newtonsoft-serializer`, `pythonDataClassPreset` → `data-class`). Matching ignores case, `-`, `_`. The upstream constants are accepted as aliases (`TS_COMMON_PRESET`, `CSHARP_NEWTONSOFT_SERIALIZER_PRESET`, `DART_JSON_PRESET`, `PYTHON_DATACLASS_PRESET`, `JS_COMMON_PRESET`, ...: `<LANG>_<NAME>_PRESET`). API: `ModelinaPresets.names(language)`, `.aliases(language, name)`, `.canonicalName(language, name)`.

Not expressible (callbacks, library-only): `typeMapping`, `constraints`, custom presets, `dependencyManager`, `logger`. Not ported: upstream `--tsJsonBinPack` (`TS_JSONBINPACK_PRESET`, D8), preset option `deriveDefault` (Rust, never read), `importsStyle` (Python, dropped), single-valued `collectionType` (Dart, dropped).

For C.006 (upstream flag → config): `--tsModelType/--tsEnumType/--tsModuleSystem/--tsRawPropertyNames` → `options`; `--tsExportType` → `completeOptions.exportType`; `--tsIncludeComments` → preset `description`; `--tsMarshalling/--tsExampleInstance` → preset `common` (`marshalling`, `example`); `--packageName` → `completeOptions.packageName` (go, java, kotlin, python, dart, scala); `--namespace` → `completeOptions.namespace` (csharp, php) / `options.namespace` (cplusplus); `--csharpNewtonsoft/--csharpSystemJson` → presets `newtonsoft-serializer`/`json-serializer`; `--csharpHashcode/--csharpEqual` → preset `common` (`hash`, `equal`, Q315); `--csharpAutoImplement` → `options.autoImplementedProperties`; `--csharpArrayType`/`--javaArrayType` → `options.collectionType`; `--goIncludeComments` → preset `description`; `--goIncludeTags` → preset `common` (`addJsonTag`); `--javaIncludeComments` → preset `description`; `--javaJackson` → `jackson`; `--javaConstraints` → `constraints`; `--pyDantic` → `pydantic`. Unset flags are omitted so `--config` values stay. Boolean aliases only enable. `--tsJsonBinPack` is rejected (D8). `processor.avro` defaults to true unless the config sets it (D22). `completeOptions` is at least `{}` so stdout is complete models. Java does not force `JAVA_COMMON_PRESET` (upstream CLI always pushes it); default Java output matches the Modelina goldens (OQ25). File contents: `testing/oracle/goldens` (D10). `testing/oracle/cli` `generate/models-*`: exit code, error code, flags only.

Example (`--config`):

```yaml
language: typescript
options:
  modelType: interface
  enumType: union
  indentation: {type: spaces, size: 4}
completeOptions:
  exportType: named
presets:
  - description
  - name: common
    options: {marshalling: true, example: false}
processor:
  jsonSchema: {allowInheritance: true}
  avro: false
```

## Oracle (D31)
- `testing/oracle/cli`: pinned `@asyncapi/cli@6.3.1` (+ its bundler/optimizer/diff versions); cases `testing/oracle/cli/cases/*.json` → goldens (exit code, `--json` stdout, file tree).
- Validation: (pointer, severity) sets vs parser-js 3.6.0 (D28).
- Markdown set: goldens from markdown-template 2.0.0 run by `@asyncapi/generator` 3.5.2 (`testing/oracle/markdown`, G.010; needs Node ≥ 24.11 to regenerate). `sampleOf`: goldens from openapi-sampler 1.3.1 (`testing/oracle/sampler`, G.009; Node ≥ 18).
- Libraries: `js-interpreter-kmp` = pinned test262 subset; `handlebars-kmp` = handlebars.js `spec/` + mustache spec.
- No Node at test time; `./gradlew build` verifies everything.

## Phases (D41)
| Phase | Content | Verified by |
|---|---|---|
| J | `js-interpreter-kmp` (external repo, D42) | test262 subset |
| H | `handlebars-kmp` | handlebars.js + mustache specs |
| C1 | CLI base, I/O, config, `generate models`, `format`, `pretty`, `new file` | `testing/oracle/cli` |
| C2 | parser `validate()` + `validate` | parser-js pointer sets |
| G1 | generator engine, set loaders, `generate fromTemplate`, `new template` | tests + example SDK set |
| G2 | `sampleOf` + `markdown` set | markdown-template + openapi-sampler goldens |
| G3 | `html` set | smoke |
| G4 | script helpers | tests |
| C3 | parser `bundle()` + `bundle` | bundler oracle |
| C4 | `asyncapi-tools` optimize, diff + commands | optimizer/diff oracle |
| D | distribution + release workflow | smoke per channel |

J ∥ C1. Tasks: `docs/porting/port-manifest.md` (J.xxx, H.xxx, C.xxx, G.xxx, D.xxx). CLI is user-tested only after D.

## Upstream sources to pin (`docs/porting/tools/fetch-upstream.sh`)
cli v6.3.1, generator 3.5.2, karate v2.1.4 (`karate-js`), test262 d5e73fc8 (done); handlebars.js 4.x, mustache spec, markdown-template 2.0.0 (v2.0.0 = 814fbe5; `package.json` says 1.6.7, npm 2.0.0 gitHead = 814fbe5; oracle overrides `@asyncapi/parser` 3.6.0, openapi-sampler 1.3.1) (G.010), html-template 3.5.6, openapi-sampler 1.3.1 (commit d143da1, untagged; = markdown-template 2.0.0 `package-lock.json`, `package.json` `^1.3.0`) (G.009); the rest pin in their first task.

html-template 3.5.6 (G.011, commit 2cc121a, tag v3.5.6; `.upstream/html-template`): its `package-lock.json` locks `@asyncapi/react-component` **3.0.3** (Apache-2.0). Vendored in `asyncapi-generator/builtin-sets/html/vendor/` (see its `NOTICE`): `browser/standalone/index.js` (2971174 B, with parser; html-template itself uses `without-parser.js`) and `styles/default.min.css` (23311 B). Embedded via Gradle-generated Kotlin (`generateBuiltInHtmlSet`, chunked string constants).

Versions used by `@asyncapi/cli` 6.3.1 (its `package-lock.json`; C.001), = `testing/oracle/cli` (npm `overrides`):

| Package | Version | Source (`.upstream/`) |
|---|---|---|
| `@asyncapi/bundler` | 1.1.1 | `cli/packages/bundler` (cli monorepo; npm gitHead 4348318 = v6.3.1 sources, only a lodash range differs) |
| `@asyncapi/optimizer` | 2.0.1 | `cli/packages/optimizer` (idem) |
| `@asyncapi/diff` | 0.6.1 | `cli/packages/diff` (idem) |
| `@asyncapi/specs` | 6.11.1 | `spec-json-schemas` @ v6.11.1 (e609fc2); also what parser-js 3.6.x locks (D28) |
| `@asyncapi/parser` | 3.6.4 | not fetched: `parser-js` stays at 3.6.0 (Modelina pin); 3.6.x patch diffs irrelevant until C.010 |
| `@asyncapi/modelina` (via modelina-cli) | 5.10.1 | not fetched: `modelina` f8e205b (v5.10.1+139, D10). `testing/oracle/cli` runs npm 5.10.1 unpatched. C.006 does not consume those file contents (OQ25): no `testing/oracle/cli` patch |
