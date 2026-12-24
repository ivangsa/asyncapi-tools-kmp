# Rules: asyncapi-tools (phase C4)

- Module `asyncapi-tools`, package `com.asyncapi.kmp.tools`; depends on asyncapi-parser only (D33).
- optimize = port of `@asyncapi/optimizer`, diff = port of `@asyncapi/diff`: same rule tables (diff: breaking / non-breaking / unclassified, user overrides), same change list order.
- Oracle: pinned optimizer/diff via `testing/oracle/cli` cases; optimize document equal as value incl. key order; diff change list exact.
- Library-first (usable from build plugins, OQ20); CLI commands in C.016 only map flags.
- Upstream bugs fixed + logged as quirks with oracle patches; `port(C.0xx): <upstream name>`.
