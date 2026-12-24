# Rules: asyncapi-cli (phases C1–C4)

Spec: `docs/porting/cli-port.md`, D24–D33, D40. Upstream `.upstream/cli` (v6.3.1) defines WHAT (commands, behavior, exit codes); HOW is idiomatic Kotlin.

- clikt 5, `SuspendingCliktCommand` in commonMain; per-platform code only for `main`, file system, env, stdin/stdout (`internal expect`). Package `com.asyncapi.kmp.cli`.
- D43: everything that is not command line (input, auth/contexts, generation steps, document text, errors, platform I/O, library API) lives in `asyncapi-engine` (`com.asyncapi.kmp.engine`). Engine internals the CLI needs are `public` + `@InternalEngineApi` (opt-in, ERROR); real public API (e.g. `engine.api`) has no marker. No clikt in the engine.
- Errors: `ApplicationError(code, exitCode)` only; exit codes = upstream ranges (`src/errors/error-codes.ts`). Every failure path has an exit-code test. `--json` → `{status, message, data, errors[{code, message}]}` on every command.
- Flags: upstream names by default. Every divergence (renamed, added, rejected, alias, no-op) = a row in the flag mapping table of `docs/porting/cli-port.md`, in the same commit. Rejected upstream flags fail with a clear message, never silently ignored (except documented no-ops).
- I/O (D30): one input-resolution service (file / URL / context / current context / `asyncapi.{json,yml,yaml}` / `-` stdin); auth + proxy on every fetch incl. remote `$ref`. Context/auth files = upstream paths and formats.
- No telemetry, no unrequested network calls (D32). `config analytics` = no-op message, exit 0.
- Commands are thin: logic lives in parser/modelina/tools/generator (library-usable); the CLI maps flags → library options → output/exit code.
- Tests: commands run in-process (commonTest, JVM + JS) against `testing/oracle/cli` goldens with the D31 equality per command; plus own tests for `config`/`new file`. No Node at test time.
- Commits: `feat(C.0xx): <command or feature>`.
