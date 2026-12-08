# Rules: js-interpreter-kmp, handlebars-kmp (phases J, H)

Generic libraries (D37, D38, D41): extractable later, so nothing AsyncAPI-specific.

- No imports from `com.asyncapi.kmp.parser|modelina|generator|cli`. No AsyncAPI terms in public API.
- Packages: `com.asyncapi.kmp.jsinterpreter` (module `js-interpreter-kmp`), `com.asyncapi.kmp.handlebars` (module `handlebars-kmp`). Sub-packages free.
- KDoc `Upstream: <path>` on each file/class (karate-v2 `karate-js/...`, handlebars.js `lib/...`).
- commonMain only; platform code only where unavoidable, as `internal expect`.
- Regexes: same behavior on `java.util.regex` and JS `RegExp` (D15). JS `RegExp` semantics the interpreter must provide (flags, `lastIndex`, unicode) are implemented explicitly, not borrowed from the host.
- Graph-safe: host values and JS objects can be cyclic; identity collections, no structural `equals`/`hashCode`/`toString` on them.

## js-interpreter-kmp (D38)
- Port of karate-v2 `karate-js`: hand-written lexer (upstream JFlex), parser, tree-walking interpreter, builtins. Dates via kotlinx-datetime.
- Sourcing, not dependency (D38): code migrated from `.upstream/karate` (v2.1.4); never add `io.karatelabs:*` to any build. Module keeps `NOTICE` with karate MIT copyright (add it if missing, J.017 at latest).
- Shared with ZenWave SDK (JVM, Java callers): public API Java-friendly (`@JvmStatic`/`@JvmOverloads`, no `suspend`, no Kotlin-only types in signatures); host bridge accepts `java.util.Map`/`List` views via Kotlin `Map`/`List`.
- No Java interop: `JavaBridge` dropped. Host values = live views of Kotlin `Map`/`List`/functions (no copy, cycle-safe).
- Sandbox by construction: no `require`, modules, I/O, timers, network, `eval` of host code. Optional step/time budget.
- Public API minimal: engine/context, eval, host-value bridge, JS value types the generator needs. Everything else `internal`.
- Done = pinned test262 subset (list committed by J.001) green on JVM and JS; per-task: unit tests from upstream `src/test` behaviors.
- Deviation from upstream semantics only to match ECMAScript (test262 wins); record in `porting/upstream-quirks.md`.

## handlebars-kmp (D37)
- Port of handlebars.js 4.x: tokenizer/parser (whitespace control), runtime (blocks, inverse/else, `@data`, partials, subexpressions, escaping), built-in helpers.
- Helpers = Kotlin functions with a typed options object; no JS function semantics. A JS-helper adapter lives in `asyncapi-generator` (G.012), not here.
- Context values = plain Kotlin `Map`/`List`/primitives (map contract), lookups with handlebars.js rules (missing = empty, no errors unless strict).
- Done = handlebars.js `spec/` + mustache spec suites green on JVM and JS. Spec tests that need JS-only features (precompile to JS source, `Handlebars.compile` of JS functions) dropped and listed in the commit body.
