# Upstream quirks (replicated, D14)

| Id | Upstream location | Behavior | Proposed fix |
|---|---|---|---|
| Q1 | `src/processors/JsonSchemaInputProcessor.ts:311-318` | `reflectSchemaNames`: `occurrence` incremented locally, never written back to `namesStack` ⇒ duplicate-name suffix is always `_1`. | Persist counter; suffix `_1`, `_2`, ... |
