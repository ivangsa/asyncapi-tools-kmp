# Rules: handlebars-kmp (phase H)

Generic libraries (D37, D38, D41): extractable later, so nothing AsyncAPI-specific.

- No imports from `com.asyncapi.kmp.parser|modelina|generator|cli`. No AsyncAPI terms in public API.
- Package: `com.asyncapi.kmp.handlebars` (module `handlebars-kmp`). Sub-packages free.
- KDoc `Upstream: <path>` on each file/class (karate-v2 `karate-js/...`, handlebars.js `lib/...`).
- commonMain only; platform code only where unavoidable, as `internal expect`.
- Regexes: same behavior on `java.util.regex` and JS `RegExp` (D15). JS `RegExp` semantics the interpreter must provide (flags, `lastIndex`, unicode) are implemented explicitly, not borrowed from the host.
- Graph-safe: host values and JS objects can be cyclic; identity collections, no structural `equals`/`hashCode`/`toString` on them.

## js-interpreter-kmp
Moved to its own repo (D42), consumed as `io.zenwave360.js:js-interpreter-kmp`; module removed here (J.R).

## handlebars-kmp (D37)
- Port of handlebars.js 4.x: tokenizer/parser (whitespace control), runtime (blocks, inverse/else, `@data`, partials, subexpressions, escaping), built-in helpers.
- Helpers = Kotlin functions with a typed options object; no JS function semantics. A JS-helper adapter lives in `asyncapi-generator` (G.012), not here.
- Context values = plain Kotlin `Map`/`List`/primitives (map contract), lookups with handlebars.js rules (missing = empty, no errors unless strict).
- Done = handlebars.js `spec/` + mustache spec suites green on JVM and JS. Spec tests that need JS-only features (precompile to JS source, `Handlebars.compile` of JS functions) dropped and listed in the commit body.
