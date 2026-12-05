# Orchestration log

Running notes for the final report to the owner (unattended mode since 2026-12-05: advance through phases, interrupt only for serious blockers).

## Workflow
- One worktree per agent batch in `../wt/<name>` (branch = name), created by the orchestrator from `main`. Agent commits there; orchestrator merges into `main`, updates manifest/quirks/OQ rows, runs `./gradlew :asyncapi-modelina:build`, pushes.
- Built-in agent `isolation: worktree` fails on this machine (`c:` vs `C:` drive-case check) → manual worktrees.
- Never junction/symlink `.upstream` into a worktree: `git worktree remove --force` followed the junction and wiped `.upstream/` once (re-fetched with `porting/tools/fetch-upstream.sh`).
- Never `git commit -a` during an unresolved merge (once committed conflict markers; fixed in 74a26ab).

## Decisions taken by owner
- D19 fix upstream quirks; D20 clean Kotlin impl, feature parity, identical generated output; D21 core design answers.

## Log
- Phase 1 (M1.001–M1.017, M1.021–M1.027, M1.029) ported JS-shaped, then D20.
- Phase 1b R.001–R.005 done (sealed MetaModel, typed CommonModel, interpreter on map-contract, Partials/Draft*/JsPropsObject deleted). Q14 (sparse tuple crash) fixed.
- R.006–R.008 done: jscompat trimmed, ProcessorOptions/ModelLogger (no global Logger), explicitApi. 352 tests.
- In progress: M1.018–M1.019 (wt/m118), parser P.001–P.004 (wt/parser), in parallel.

## For the final report
- OQ10 (jsTrim) open; OQ1–3, OQ5–7 open (non-blocking).
- Q3 fix changes JS MarshallingPreset / C# Newtonsoft snapshots (fixed expectation when ported).
- 18 interpreter discriminator/nullable/const specs deferred to M3.001–003.
