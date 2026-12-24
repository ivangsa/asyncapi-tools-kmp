# Research: template technology for a KMP AsyncAPI Generator

Status: research input for grilling. Date: 2026-12-05. Not a decision.

## 1. What generator templates are today

Source: `asyncapi/generator` (monorepo: `apps/generator`, `apps/react-sdk`, `packages/components`, `packages/helpers`, `packages/templates`).

- The Nunjucks engine is deprecated (removal planned for Oct 2025). React is the only engine that matters.
- A "React" template is **JS code**, not a text template. `template/**/*.js` exports `async function({ asyncapi, params })` and returns JSX.
- The rendering primitives are just `File`, `Text` (indent, newLines) and `Indent` (`apps/react-sdk/src/components`). React is used only as a composition mechanism, with no DOM and no state.
- The real content is **JS template literals** with `${...}`, `.map().join()` and conditionals inside `<Text>`, e.g. `packages/templates/clients/websocket/java/quarkus/components/OnTextMessageHandler.js`.
- Shared logic sits in `@asyncapi/generator-helpers` (getServer, getClientName, toCamelCase...) and in reusable components in `@asyncapi/generator-components` (MethodGenerator, SendOperations, OnMessage...). It is multi-language through config maps.
- Templates consume the **parser-js Document API** (`asyncapi.operations()`, `server.pathname()`, `operation.id()`), not raw JSON.
- Third-party templates are npm packages, loaded dynamically by the generator.

Consequences:
1. A port of templates = a port of **code** (functions that compose text). It does not reduce to "pick a text template language".
2. A KMP generator also needs a **navigable AsyncAPI model API** (the equivalent of the parser-js `AsyncAPIDocument`) on top of the parser's map of maps. That is a prerequisite and its own spec.
3. Dynamic loading of third-party code is the hard requirement: JVM can (ServiceLoader, classloaders), JS can (dynamic import), Kotlin/Native cannot load Kotlin code at runtime.

## 2. Options

### A. Kotlin internal DSL (type-safe builders + raw strings)
Templates and components are Kotlin functions. A small `generator-sdk` in commonMain offers `file(name) { }`, `text(indent, newLines) { }`, `indent(n) { }` and a renderer to string/files.

- Mapping from today: JSX component → `fun Builder.component(props)`. Template literal → Kotlin raw string `"""..."""` with `${}`. `.map().join("\n")` → `joinToString("\n")`. Almost mechanical, a good fit for agent-driven porting with the TS output as oracle.
- All targets (JVM, JS, Native, Wasm). Zero dependencies. Type-checked against the model API. Unit-testable as plain functions.
- Cost: templates must be compiled. Third-party templates = Kotlin libraries (Maven/npm artifacts), discovered by registry / ServiceLoader on JVM, or bundled into a custom CLI distribution. No "drop a folder of templates and run" on Native.

### B. Interpreted text engine in commonMain
Lets end users write/override templates without compiling, on every target.

| Engine | Syntax | Targets | Health | Fit |
|---|---|---|---|---|
| **korlibs-template** (ex-KorTE, `org.korge:korlibs-template`) | Twig/Jinja/Django superset, Liquid-ish, filters, macros, async | JVM, JS, Wasm, mingwX64, linux, macOS, iOS... | 6.1.0 (Apr 2026). Effectively a single maintainer (soywiz), low adoption. Pulls korlibs-string/serialization/platform | Best KMP option for logic-capable templates |
| **KTM** (`net.orandja.ktm`) | Mustache (logic-less) | JVM, JS, Wasm, all native | 1.0.3 (Mar 2024), last push Feb 2025, ~28 stars | Too limited for current templates (conditionals over operations, casing, per-language config) |
| KTML (`ktool-dev/ktml`) | HTML components compiled to Kotlin | JVM, Native (no JS) | active, small | HTML only: discard |
| Pebble, FreeMarker, Handlebars.java, JTE/kte, Mustache.java | various | **JVM only** | mature | Breaks the multiplatform goal: discard for core |

Note: the August 2025 Kotlin Slack consensus was that "the only pure KMP Handlebars-like engine is KorTE".

### C. Embed a JS engine and run the existing React templates
`quickjs-kt` (dokar3; JVM, Android, Native, Apache-2.0), `kuickjs`, Cash App Zipline.

- Maximum compatibility with the existing template ecosystem, in theory.
- In practice: templates need a Babel/JSX transpile step, npm module resolution, `@asyncapi/parser` (parser-js) at runtime, and Node APIs. That means shipping half of Node inside the native lib, which is the very problem the issue wants to remove. Native binaries per platform, quickjs-kt still alpha.
- Discard as the main path. At most a far-future "legacy template bridge" experiment.

### D. Hybrid: A for official templates/components, B as an optional extension
- Official templates and the components library in the Kotlin DSL (A).
- An optional module `asyncapi-generator-textengine` (korlibs-template) for user-supplied, non-compiled templates and per-file overrides, rendering against the same model API.
- Keeps the core dependency-free and type-safe while still offering "no-compile" customization where it matters.

## 3. Recommendation

**A now, D later if users ask for it.**

1. The current templates are already code (functions + string interpolation). A Kotlin DSL is the closest equivalent and the easiest to port and verify mechanically.
2. It is the only option that is first-class on every target, including the Native lib for .NET/Python, with no third-party risk.
3. No text engine has a healthy KMP ecosystem. The best one (korlibs-template) is capable but has a bus factor of one. Keep it at the edge, behind our own interface, so it can be replaced.
4. Third-party extensibility in v1 = Kotlin artifacts. Revisit when there is real demand.

## 4. Prerequisites and open questions for grilling

- **Model API**: a typed, navigable AsyncAPI v2/v3 model over the parser map (`asyncapi.operations()`, `channel.address()`...). Does it live in `asyncapi-parser` or in its own module? Is it generated from the spec JSON Schemas?
- **generator-sdk** surface: File/Text/Indent semantics must match react-sdk exactly (indentation, newLines, trailing newline) so TS output can serve as an oracle.
- **Helpers/components**: port `generator-helpers` and `generator-components` first. Templates are thin on top of them.
- **Template packaging/discovery**: registry vs ServiceLoader vs CLI-bundled. Params schema (today in `package.json` `generator` config).
- **Hooks** (`apps/hooks`): same question as templates (code → Kotlin).
- **Models**: templates call Modelina (`Models` component). Wire to `asyncapi-modelina`.
- **Oracle**: run the TS generator on the same AsyncAPI fixtures and diff generated trees.

## Sources

- https://github.com/asyncapi/generator (apps/react-sdk, packages/components, packages/templates)
- https://asyncapi.com/docs/tools/generator/migration-nunjucks-react
- https://unpkg.com/@asyncapi/generator@2.7.1/CHANGELOG.md
- https://central.sonatype.com/artifact/org.korge/korlibs-template, https://docs.korge.org/templates, https://github.com/korlibs/korlibs-template
- https://awesome.ecosyste.ms/projects/github.com%2Fkorlibs-archive%2Fkorte
- https://github.com/L-Briand/KTM
- https://github.com/ktool-dev/ktml
- https://github.com/dokar3/quickjs-kt, https://github.com/cashapp/zipline
- https://slack-chats.kotlinlang.org/t/30095592/i-m-looking-for-a-text-template-engine-like-handlebars-but-w
