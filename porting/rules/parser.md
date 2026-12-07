# Rules: asyncapi-parser additions (G.001, C.009–C.010, C.012)

- New capabilities are opt-in pipeline steps next to `dereference()`/traits/schema formats (D2, D4): `validate()` (D28), `bundle()` (D33). Default parse output unchanged; existing parser goldens must stay identical.
- Problems → `parserDiagnostics` (severity, code, message, JSON pointer, line/column when source is known). Never throw for document problems; throw only for API misuse.
- `validate()` (D28): load errors, unresolved `$ref`, JSON Schema against vendored `@asyncapi/specs` schemas (pinned, OQ23), existing parser checks. Oracle = (pointer, severity) set vs parser-js 3.6.0; messages free. No Spectral/semantic rules.
- `bundle()` (D33): inline external `$ref`s via JSRP loaders; oracle vs pinned `@asyncapi/bundler`, document equal as value incl. key order.
- JSONPath (G.001, D35): port of ZenWave `dsl-kotlin` `JSONPath` (+ its tests): properties, arrays, wildcards, simple filters over map-contract values. No typed document layer.
- Parser API is suspend where it loads (D8 applies to Modelina only). Java blocking wrappers per D9.
- Parser quirk rules (D2/D10): ids/order that drive Modelina names stay parser-js-identical; other upstream bugs fixed + logged.
