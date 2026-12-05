# Upstream quirks (fixed in the port, D19; D14 superseded)

Until each row is marked fixed, the code may still replicate it (ported under D14). "Proposed fix" = our behavior.

| Id | Upstream location | Behavior | Proposed fix |
|---|---|---|---|
| Q1 | `src/processors/JsonSchemaInputProcessor.ts:311-318` | `reflectSchemaNames`: `occurrence` incremented locally, never written back to `namesStack` ⇒ duplicate-name suffix is always `_1`. | Persist counter; suffix `_1`, `_2`, ... |
| Q2 | `src/helpers/FormatHelpers.ts` `replaceSpecialCharacters` | Index over code points (`[...string]`) compared with `string.length - 1` (UTF-16 units) ⇒ astral chars before the end add a trailing separator after the last replacement. | Compare against code-point count. **Fixed (D19).** |
| Q3 | `src/helpers/FormatHelpers.ts` `indent` (multiline) | `accumulator === ''` check in reduce drops leading blank lines (`"\n\nfoo"` → `" foo"`). | Track first-line by index, not by empty accumulator. **Fixed (D19).** Changes output: JS `MarshallingPreset`, C# `NewtonsoftSerializerPreset` snapshots need fixed expectation. |
| Q4 | `src/models/Draft{4,6,7}Schema.ts` `internalToSchema` | `properties`/`patternProperties`/`definitions`/`dependencies` = `null` ⇒ `Object.entries(null)` TypeError. Replicated ("Cannot convert undefined or null to object"). | Skip null. |
<<<<<<< HEAD
| Q5 | `src/models/ConstrainedMetaModel.ts:34-36` `getNearestDependencies` | Default `alreadyVisitedNodes` array is module-level and only shallow-copied by `mergePartialAndDefault` ⇒ calls without arg share/grow it; later calls skip models visited by earlier ones. On JVM also shared across threads. | Fresh list per call. **Fixed (D19).** |
| Q6 | `src/utils/Partials.ts:20` `isClass` | Reads `obj.constructor` unguarded ⇒ TypeError on null/undefined partial values. | Guard null. |
| Q7 | `src/utils/Partials.ts:47` `else if (prop)` | Falsy partial values (`false`, `0`, `""`) never override the default. | `prop !== undefined`. |
| Q8 | `src/helpers/Constraints.ts:7-13` `NO_NUMBER_START_CHAR` | `!isNaN(+firstChar)`: JS `+" "` (any whitespace/line terminator) is 0 ⇒ `" a"` → `"number_ a"`. | Only `[0-9]` counts as number start. |
=======
| Q5 | `src/models/ConstrainedMetaModel.ts:34-36` `getNearestDependencies` | Default `alreadyVisitedNodes` array is module-level and only shallow-copied by `mergePartialAndDefault` ⇒ calls without arg share/grow it; later calls skip models visited by earlier ones. On JVM also shared across threads. | Fresh array per call. |
| Q6 | `src/utils/Partials.ts:20` `isClass` | Reads `obj.constructor` unguarded ⇒ TypeError on null/undefined partial values. | Guard null. **Fixed (D19).** |
| Q7 | `src/utils/Partials.ts:47` `else if (prop)` | Falsy partial values (`false`, `0`, `""`) never override the default. | `prop !== undefined`. **Fixed (D19).** |
| Q8 | `src/helpers/Constraints.ts:7-13` `NO_NUMBER_START_CHAR` | `!isNaN(+firstChar)`: JS `+" "` (any whitespace/line terminator) is 0 ⇒ `" a"` → `"number_ a"`. | Only `[0-9]` counts as number start. **Fixed (D19).** |
>>>>>>> p1-h
| Q9 | `src/models/CommonModel.ts` `removeType`/`mergeTypes`, `src/interpreter/Utils.ts` `isModelObject` | `type` as string ⇒ `.includes` is substring match (`'xobjecty'.includes('object')`). | Compare equality. |
| Q10 | `src/models/CommonModel.ts` `addItemTuple` | Warn message single-quoted ⇒ `${index}` printed literally. | Template literal. |
| Q11 | `src/models/CommonModel.ts` `addProperty`/`addPatternProperty`/`mergeProperties` | `{}[name] !== undefined` also true for `Object.prototype` keys (`constructor`, `toString`, `__proto__`) ⇒ merge branch. **Not replicated** (plain key lookup); see OQ12. | `Object.hasOwn`. |
| Q12 | `src/models/CommonModel.ts` `internalToSchema` | `const` deep-copied ⇒ object/array const become `CommonModel`/copied arrays. | Copy `const` verbatim. |
| Q13 | `src/models/CommonModel.ts` `mergeCommonModels`/`mergeProperties` | `mergeTo.const \|\| mergeFrom.const` drops falsy consts (0, false, ""); `mergeProperties` doesn't re-apply falsy `const`. | `??`. |
