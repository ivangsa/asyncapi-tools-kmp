# Upstream quirks (replicated, D14)

| Id | Upstream location | Behavior | Proposed fix |
|---|---|---|---|
| Q1 | `src/processors/JsonSchemaInputProcessor.ts:311-318` | `reflectSchemaNames`: `occurrence` incremented locally, never written back to `namesStack` ⇒ duplicate-name suffix is always `_1`. | Persist counter; suffix `_1`, `_2`, ... |
| Q2 | `src/helpers/FormatHelpers.ts` `replaceSpecialCharacters` | Index over code points (`[...string]`) compared with `string.length - 1` (UTF-16 units) ⇒ astral chars before the end add a trailing separator after the last replacement. | Compare against code-point count. |
| Q3 | `src/helpers/FormatHelpers.ts` `indent` (multiline) | `accumulator === ''` check in reduce drops leading blank lines (`"\n\nfoo"` → `" foo"`). | Track first-line by index, not by empty accumulator. |
| Q4 | `src/models/Draft{4,6,7}Schema.ts` `internalToSchema` | `properties`/`patternProperties`/`definitions`/`dependencies` = `null` ⇒ `Object.entries(null)` TypeError. Replicated ("Cannot convert undefined or null to object"). | Skip null. |
| Q5 | `src/models/ConstrainedMetaModel.ts:34-36` `getNearestDependencies` | Default `alreadyVisitedNodes` array is module-level and only shallow-copied by `mergePartialAndDefault` ⇒ calls without arg share/grow it; later calls skip models visited by earlier ones. On JVM also shared across threads. | Fresh array per call. |
| Q6 | `src/utils/Partials.ts:20` `isClass` | Reads `obj.constructor` unguarded ⇒ TypeError on null/undefined partial values. | Guard null. |
| Q7 | `src/utils/Partials.ts:47` `else if (prop)` | Falsy partial values (`false`, `0`, `""`) never override the default. | `prop !== undefined`. |
| Q8 | `src/helpers/Constraints.ts:7-13` `NO_NUMBER_START_CHAR` | `!isNaN(+firstChar)`: JS `+" "` (any whitespace/line terminator) is 0 ⇒ `" a"` → `"number_ a"`. | Only `[0-9]` counts as number start. |
