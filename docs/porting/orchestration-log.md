# Orchestration log

Running notes for the final report to the owner (unattended mode since 2026-12-05: advance through phases, interrupt only for serious blockers).

## Workflow
- One worktree per agent batch in `../wt/<name>` (branch = name), created by the orchestrator from `main`. Agent commits there; orchestrator merges into `main`, updates manifest/quirks/OQ rows, runs `./gradlew :asyncapi-modelina:build`, pushes.
- Built-in agent `isolation: worktree` fails on this machine (`c:` vs `C:` drive-case check) → manual worktrees.
- Never junction/symlink `.upstream` into a worktree: `git worktree remove --force` followed the junction and wiped `.upstream/` once (re-fetched with `docs/porting/tools/fetch-upstream.sh`).
- Never `git commit -a` during an unresolved merge (once committed conflict markers; fixed in 74a26ab).

## Decisions taken by owner
- D19 fix upstream quirks; D20 clean Kotlin impl, feature parity, identical generated output; D21 core design answers.

## Log
- Phase 1 (M1.001–M1.017, M1.021–M1.027, M1.029) ported JS-shaped, then D20.
- Phase 1b R.001–R.005 done (sealed MetaModel, typed CommonModel, interpreter on map-contract, Partials/Draft*/JsPropsObject deleted). Q14 (sparse tuple crash) fixed.
- R.006–R.008 done: jscompat trimmed, ProcessorOptions/ModelLogger (no global Logger), explicitApi. 352 tests.
- M1.018–M1.019 done: CommonModelToMetaModel, JsonSchemaInputProcessor (sync + suspend $ref via json-schema-ref-parser-kmp), InputProcessor. Q1, Q15 fixed; oracle patches Q1/Q12/Q13/Q15.
- 2026-12-05: 5-hour usage limit hit mid-batch; agents resumed after reset.
- One transient build failure after merging m118 (green on rerun, no changes); likely Gradle contention with parallel parser build.
- Parser P.001–P.004 done (assignParserIds, Avro + OpenAPI convertSchemaFormats, map-contract test; 103 tests; parser oracle `testing/oracle/parser/` with 6 parser-js goldens, exact). Quirk ids renumbered Q16–Q29 (collision with Q15).
- M1.020 done (AbstractGenerator/AbstractRenderer/Preset: public types with internal constructors; presets = data classes of fun-interface hooks), M1.028 dropped. **Phase 1 complete.**
- Oracle corpus done: 363 goldens (examples 86 from 72 upstream examples; asyncapi 276 = 23 spec v3.0.0 docs × 12 langs). No upstream crashes. Skips in testing/oracle/cases/*/SKIPPED.md. spec repo pinned v3.0.0 in fetch-upstream.
- Phase 2 TypeScript done (M2.001–M2.004): all TS generator snapshots byte-identical; golden runner 47/47 runnable (24 typescript + 22 examples + smoke), 340 skipped (other langs / non-JSON-Schema input). Found+fixed M1.018 bug (null in `examples` placeholder). M5.010 pulled forward.
- Phase 3 OpenAPI+Swagger done (Q40 fixed; jsObjectEntries for JS integer-key order; 10 openapi goldens). Avro done (D22 `ProcessorOptions.avro`, Q50/Q51 fixed, Q52 logged; 12 avro goldens). TS goldens 60+ passing.
- 2026-12-06: second 5-hour limit hit; resumed.
- Merge of m3v needed manual conflict resolution + a missing import fix (f1a84bb).
- Phase 3 AsyncAPI done: AsyncApiInputProcessor on parser map contract; asyncapi TS goldens 23/23 + examples 4/4; TS runner 101 pass. Q30–Q33 fixed (Q33 patches parser-js in oracle node_modules). OQ7 closed (parity of order/naming confirmed). **Phase 3 complete.**
- Phase 4 Kotlin done (45/45 kotlin goldens incl. 23 asyncapi; Q80 fixed, Q81 logged). C# done (52/52 csharp goldens; Q60 fixed, Q61; Q3 fixed expectation in Newtonsoft snapshots). Java (wt/m4j) in progress. Phase 5: Go (wt/m5go), Python (wt/m5py), Rust (wt/m5rs) in progress.
- 2026-12-06/07: third 5-hour limit hit; resumed.

## For the final report
- Core: port's $ref dereference drops sibling keywords (e.g. `default` next to `$ref`), upstream keeps them (= OQ2, json-schema-ref-parser-kmp). Worked around in java inputs; needs library option.
- Goldens have stale oracle stamps per group (content OK); regenerate all at the end with one oracle build.
- Core bug candidate (all generators): properties `type` + `reserved_type` both constrain to `reservedType`, one property is lost (noDuplicateProperties gap). Found in Scala port; not yet a quirk row.
- Scala: enum value "Value" generates invalid Scala (`val Value: X.Value = Value("Value")`), kept in golden `scala/types-default`.
- Rust Q113 kept (enum key step order: self/Self → ReservedSelf, `_` → empty key) — same order in all generators.
- Rust CommonPreset options: data class defaults true; upstream partial options → missing flags false (golden runner refuses partial cases).
- Swagger path-level `parameters` ignored, as upstream (not logged as quirk) — candidate fix.
- Goldens carry mixed oracle stamps (only regenerated per group); regenerate all once phase 3 lands.
- Corpus gaps: cli fixtures and converted 2.x docs not yet added; examples with custom preset/typeMapping/constraint functions not expressible in JSON cases (cover via Kotlin tests); asyncapi-avro-schema golden needs Avro opt-in (D3).
- Parser keeps 4 upstream quirks on purpose (Q16, Q17, Q24, Q25): needed for parser-js id parity (ids drive Modelina model names) or asserted by upstream spec. Exception to D19, justified by D10 output parity.
- AsyncAPI end-to-end goldens (phase 3) hitting parser fixes Q18–Q23, Q26–Q29 need oracle patches on parser-js / schema-parsers too, not only Modelina.
- map-contract corrected: not every schema gets x-parser-schema-id (Modelina must fall back to $id); D4 wording corrected (no x-parser-original-schema-format in parser-js 3.x).
- json-schema-ref-parser-kmp gaps (fix in library): OQ2 ($ref sibling precedence: upstream siblings win, JSRP target wins), OQ16 (circular $ref left unresolved with OnCircular.RESOLVE in 0.9.24; no map-input API → JSON text round-trip), OQ17 (default baseUri memory://anonymous vs cwd).
- OQ10 (jsTrim) open; OQ1–3, OQ5–7 open (non-blocking).
- Q3 fix changes JS MarshallingPreset / C# Newtonsoft snapshots (fixed expectation when ported).
- 18 interpreter discriminator/nullable/const specs deferred to M3.001–003.
- Java done (M4.006–012): 110/110 java goldens (72 java incl. 54 spec-* converted to 3.0, 15 examples, 23 asyncapi). Q70–Q73 fixed. **Phase 4 complete.** Rust (43), Scala (41), Python (47), Go (43) done earlier.
- Dart done (M5.003–005). Upstream renders Dart enum items as values (`enum States { "Texas" }`), which is invalid Dart. Kept for parity; a fix needs a new output design (owner decision).
- JS done (M5.011–013): Q140 fixed; Q141 kept (additionalProperties marshalled as nested key; fixing changes JSON format).
- C++ done (M5.001–002): Q160/Q161 fixed; Q162 kept (enum `key = value` branch dead). Core: renamed property key can collide with another property's formatted name and overwrite it (e.g. `enum` vs `reservedEnum`) — same family as reserved_type collision.
- PHP done (M5.014–017): Q150–Q152 fixed. Not fixed (shared core): enum values differing only in case collapse to one key (Q113 family); enum values in PHP double quotes not escaped (`$`). **Phase 5 complete.**
- Phase 6 done (M6.001–014): generateToFiles on generators (no FileGenerator classes), Rust generateToPackage; ensureFilesWritten dropped (D8).
- Java API (M6.015): @JvmOverloads (209), <Lang>Presets/<Lang>Constrainers holders, ModelinaBlocking for $ref entry points. No builders (options up to ~15 positional params; possible follow-up). CLAUDE.md rule 8 (no kotlin.jvm in commonMain) should allow interop annotations — owner to reword.
- Core fixes: Q180 (property-key collision → `reserved_` re-constrain, all 12 langs, `*/collisions-default`), Q181 (TS class dropped boolean/number consts from ctor/unmarshal), Q182 (truthy const checks → non-null). OQ18 closed. All 674 goldens regenerated with one oracle build (659 stamp-only, 27 new). `testing/oracle/build-modelina.sh` honors `UPSTREAM_DIR`.
- Java builders (M6.016): 104 builders (options, preset options, presets/hook groups, constraints, ProcessorOptions, parser options); TypeMapping/Constraints via toBuilder(); GoPreset.enum setter = enumPreset (Java keyword). D9 updated.
- J.001 done: karate @ v2.1.4 (karate-js), test262 @ d5e73fc; subset 21.5k files (18.7k run); async/generators/Promise/BigInt out (JVM virtual threads / BigInteger upstream). Manifest J.003–J.006 upstream file names stale (lexer no longer JFlex). Upstream harness run (Maven) was denied by permissions — owner may allow it so J.008 starts from upstream's pass list.
- C.001 done: testing/oracle/cli (Node ≥ 24.11), 16 seed cases; bundler/optimizer/diff live in cli/packages; @asyncapi/specs 6.11.1 pinned. Upstream `generate models` on 3.x docs yields 0 models (exit 0); npm Modelina 5.10.1 names differ from pinned f8e205b → OQ25 (decide before C.006). Upstream telemetry on by default (New Relic).
- C.002 done: clikt 5.2.1 skeleton, 84 upstream error codes, --json envelope, JVM/Node mains; stubs exit 1; flag table (53 same, 11 TBD, 10 rejected, 6 out, 5 added, 5 alias, 2 no-op). D.001 note: clikt/mordant loads JNA → fat jar needs `Enable-Native-Access: ALL-UNNAMED` or switch to clikt-core.
- J.002 done: JsLexer (69 tests), Q200–Q203. Phase J re-split into J.002–J.018 (karate-js v2.1.4 file names); test262 green = J.018.
- C.003 done: input resolution, contexts, auth, proxy (Q300–Q302). Proxy on Node only via env + NODE_USE_ENV_PROXY=1 (flags → exit 42). JSRP gaps (OQ22): withAuthentication no-op for HTTP, no proxy, untyped HTTP errors → sent to JSRP agent.
- J.004 done: JsParser, Q206–Q218; test262 parse-only 13826/14497 (671 fail: 297 out-of-scope untagged → J.018 skips, 334 regexp → J.014, ~40 open). Flaky :asyncapi-modelina:jvmTest seen once (not reproduced).
- C.004 done: config commands, Q303 ($VAR auth token resolved from env, unset → 54), Q304 (header split at first =). `config versions` repository URL = github.com/asyncapi/asyncapi-tools-kmp (owner to confirm final home).
- J.005 done: value/object model, Q219–Q225; SlotTable moved to J.007; Engine.current plain var (J.009 must make concurrent-safe on JVM).
- C.005 done: ModelinaConfig.fromMap + ModelinaRunner + preset registry (23 presets, kebab-case per language, upstream constants as aliases); 30 goldens reproduced from config. No standalone YAML/JSON reader exposed by parser (C.006 uses JSRP).
- C.007/C.008 done: format, pretty (own YamlEmitter, comments dropped), new file (examples embedded); Q310; CliGolden test helper for testing/oracle/cli cases.
- J.006 done: Terms + PropertyAccess, Q226–Q239; jsDoubleToString expect/actual (JVM copy of Modelina jscompat). Parallel Gradle runs caused transient :asyncapi-parser:jvmTest EOF failures. From 2026-12-08: mechanical tasks via Grok (owner, until 12-14).
- G.001 done: JSONPath (public, parser); IdentitySet linear scan → `..` O(n²) on huge docs (watch in generator).
- H.001 done: handlebars-kmp, pins handlebars.js v4.7.10 + mustache spec v1.4.3; 305 extracted cases, 190 need JS helpers, mustache 168; suites opt-in until H.005.
- 2026-12-08 D42: js-interpreter-kmp moves to an external repo (io.zenwave360.js:js-interpreter-kmp). Grok J.007 job stopped (no changes yet). J.R removes the module once published.
- C.009 done: json-schema-validator-objects 0.5.5 OK (own lazy element wrapper, @ExperimentalApi); 248/249 docs match parser-js pointers; schemas 2.0.0–3.1.0 vendored as generated Kotlin in C.010. JSRP JS OnMissing.SKIP throws on http failure (JVM skips) — JSRP bug.

## Block review (H.002, C.014, C.012, C.010, G.002), 2026-12-08
- Grok outputs merged after GPG unlock. Merge fixed cp1252 `§` in upstream-quirks.md; CLI mocha timeout 60s (flake).
- Opus review: blocking = H.002 standalone whitespace regex mismatch (blank lines before block tags). High: duplicated loader fields after C.010/C.012 merge; optimizer no Java blocking API (D9); optimizer skips validation. Medium: YAML test weak, no optimize oracle test, bundler cycles w/o quirk, JS error capture in bundler. Sent to fix agent (wt/review-fixes-1).
- G.002: OQ26 (service name casing, reply w/o messages) provisional.
- Review fixes merged (cfa5edd, ad3aaf5, 25ad6a1): all fixed except O(n²) identity scans in tools (documented). New quirks Q311 (bundler local cycles kept), Q312 (invalid-yaml parity deviation), Q405 (optimizer stale Move/Reuse); testing/oracle/cli patch mechanism + Q400/Q405 patches, 2 optimize goldens regenerated.
- TODO on C.015 merge: Grok was told Q405–Q419 → renumber its quirks from Q406.

## Block 2 (C.011, C.013, H.003, C.015), 2026-12-08
- Merged. Integration fixes: bundle CLI maps `parser`/`BUNDLER_CIRCULAR_REFERENCE` codes; tools TestPaths generators merged; Q400 row deduped; C.015 quirks renumbered Q406–Q413.
- H.003 deferred inline partials/@partial-block → added to H.004 prompt (D37 "partials").
- OQ25 decided by orchestrator (to report): `generate models` file contents vs testing/oracle/goldens (D10); testing/oracle/cli generate goldens only for exit codes/flags. C.006 launched with it.
- Grok tends to fill quirk ranges with marginal rows (Q320–Q339): prompts now say not to invent rows.
- Next: H.004, C.016, C.006 (Grok); G.003 (opus).
- G.003 merged (d34a57f). OQ27: option types string/boolean/number/enum only; undeclared `-p` keys = error → G.004 must declare built-in generator options (role, operationIds, ...); semver subset; `parse` suspend because JSRP has no public sync YAML reader (JSRP ask for user).
- G.006 launched (sonnet, wt/g006).

## Block 3 (H.004, C.016, C.006, G.003, G.006), 2026-12-08
- Merged; CLI phase C complete. H.005 on Grok.
- Review 2: no blockers. High: JS loader Node errors not caught (diagnostics contract); generate models goldens compared by substring. Medium: D9 gaps in generator suspend API; inflate/zip hardening (CRC, Huffman validation, total cap); code duplication (IdentitySet x5, YAML emitter x3, JsonText x2) → deferred (build task); quirk rows that are scope decisions (Q326/Q327 → D28 divergence; Q338 + score:null → OQ). Sent to fix agent (wt/review-fixes-2).

## Block 4 (review fixes 2, H.005, G.004), 2026-12-09
- Review fixes 2 merged (zip hardening, JS loader errors, Java facades, byte-exact generate models, Q320 oracle patch, OQ29).
- H.005: suites on by default; handlebars 464 pass/31 excl, mustache 120/74 excl (same as handlebars.js spec.js).
- G.004 merged: TemplateGenerator (sync), HelperLibrary hook, writer abstraction, built-in options implicit (OQ27(2) resolved). OQ27 new: (7) models dir, (8) force-write git rule → G.007, (9) HTML escaping default for code templates.
- Next: G.005, G.007 on Grok.

## Block 5 (G.005, G.007, G.009, G.008), 2026-12-09
- Grok quota exhausted (HTTP 402) mid G.005/G.007 → finished by sonnet agents from the partial clones. Claude agents from here on.
- G.005 helpers (~45; Java/Spring ones dropped), G.007 fromTemplate/new template (OQ27(8) git rule, OQ28 proxy/auth per redirect hop; Q350–Q352), G.009 openapi-sampler 1.3.1 (99 tests, 504-sample oracle, Q370–Q372, testing/oracle/sampler patch Q371), G.008 TS SDK example set (7 expected trees, tsc --strict clean via README script).
- OQ27 new: (10) byMessage ignores role/filters. Template-author gaps: `{{#imports}}` eats trailing newline; no string-literal escape helper.
- Running: G.010 markdown (opus), G.011 html (sonnet).

## Block 6 + stop point (G.010, G.011, review 3), 2026-12-09
- G.010 markdown (33 byte-exact goldens, Q373–Q376 + testing/oracle/markdown patches, `file` option type → OQ27(11)); G.011 html (react-component 3.0.3 vendored).
- Review 3 blockers fixed: target paths into `.git/`, ADS, device names; git resolved from PATH only with fsmonitor/hooks off (OutputSafety + loader clone, follow-up 0e3f2d1: `--`, validated git specs). html moved to module `asyncapi-generator-html` (generator jar 971→295 KB pre-markdown; JS 9.6→0.4 MB). Exit codes aligned; reserved option names; case-insensitive collisions.
- Full `./gradlew build` green at a2eb589 (+ generator/cli after 0e3f2d1).
- Remaining tasks all blocked on published `io.zenwave360.js:js-interpreter-kmp` (G.012, J.R → D.001..D.005).
- Deferred: shared utilities across modules (IdentitySet x5, YAML emitter x3, JsonText x2) need a sharing design (opt-in internal API in parser vs common module).
