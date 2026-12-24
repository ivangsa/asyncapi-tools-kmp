# Port manifest: Modelina

Generated from `.upstream/modelina` @ `f8e205b` (5.10.1+139) by `docs/porting/tools/gen_manifest.py`; from now on edited by hand (status, assignments, splits).

- Status: `todo` | `wip` | `done` | `blocked` | `deferred` | `out`. One task = one commit `port(<id>): <summary>`.
- Order inside a phase = dependency order. `deps` = tasks of the same phase that must be `done` first; earlier phases are implicitly required.
- Files that import each other upstream (TS allows import cycles) are merged into one task.
- `index.ts` re-export files are not tasks.

## Phase 0: infra

| id | task | status |
|---|---|---|
| M0.001 | package skeleton `com.asyncapi.kmp.modelina.{input,interpreter,metamodel,split,constrain,render,generators}` + test source layout | done |
| M0.002 | `IdentityMap` / `IdentitySet` (identity-keyed, insertion-ordered), common | done |
| M0.003 | `jscompat`: literal port of `change-case` ^4.1.2 | done |
| M0.004 | `jscompat`: `jsonStringify` + JS number formatting | done |
| M0.005 | `.snap` reader (jest snapshot format), usable from `commonTest` on JVM + JS | done |
| M0.006 | upstream test fixtures + `.snap` files pinned into the repo; resource path helper for JVM + JS tests | done |
| M0.007 | `testing/oracle/` Node harness pinned to `f8e205b`, golden format, first case + Kotlin golden reader | done |

## Parser tasks (prereq of phase 3, independent of Modelina)

| id | task | upstream | status |
|---|---|---|---|
| P.001 | `assignParserIds()` (D2) | parser-js `src/custom-operations/anonymous-naming.ts` | done (+ `apply-unique-ids.ts`; parity goldens `testing/oracle/parser`) |
| P.002 | `convertSchemaFormats()` Avro (D4) | `asyncapi/avro-schema-parser` | done (+ parser-js `parse-schema.ts`) |
| P.003 | `convertSchemaFormats()` OpenAPI (D4) | `asyncapi/openapi-schema-parser` | done (+ `@openapi-contrib/openapi-schema-to-json-schema` 3.2.0) |
| P.004 | map-contract conformance test (D13) | `docs/map-contract.md` | done (`MapContractTest`) |

## Phase 1: core

| id | upstream src | loc | specs | snapshots | deps | status |
|---|---|---|---|---|---|---|
| M1.001 | `generators/AbstractDependencyManager.ts` | 15 | - | - | - | done |
| M1.002 | `models/MetaModel.ts` | 123 | - | - | - | done |
| M1.003 | `models/InputMetaModel.ts` | 10 | - | - | M1.002 | done |
| M1.004 | `utils/Partials.ts` | 62 | `test/utils/Partials.spec.ts` | - | - | dropped (D20/D21, removed by R.00x) |
| M1.005 | `helpers/DependencyHelpers.ts`<br>`models/ConstrainedMetaModel.ts` | 365 | `test/helpers/DependencyHelpers.spec.ts`<br>`test/models/ConstrainedMetaModel.spec.ts` | - | M1.002, M1.004 | done (29/31 ConstrainedMetaModel spec tests deferred to M1.022) |
| M1.006 | `models/OutputModel.ts` | 50 | `test/models/OutputModel.spec.ts` | - | M1.003, M1.005 | done |
| M1.007 | `helpers/FormatHelpers.ts` | 251 | `test/helpers/FormatHelpers.spec.ts` | - | - | done |
| M1.008 | `utils/LoggingInterface.ts` | 51 | `test/utils/LoggingInterface.spec.ts` | - | - | done |
| M1.009 | `models/CommonModel.ts` | 859 | `test/models/CommonModel.spec.ts` | - | M1.008 | done |
| M1.010 | `interpreter/Utils.ts` | 59 | `test/interpreter/unit/Utils.spec.ts` | - | M1.009 | done (14/15: BigInt test skipped, no BigInt in map contract) |
| M1.011 | `models/Draft4Schema.ts` | 112 | `test/models/Draft4Schema.spec.ts` | - | - | dropped (D20/D21, removed by R.00x) |
| M1.012 | `models/Draft6Schema.ts` | 123 | `test/models/Draft6Schema.spec.ts` | - | - | dropped (D20/D21, removed by R.00x) |
| M1.013 | `models/Draft7Schema.ts` | 133 | `test/models/Draft7Schema.spec.ts` | - | - | dropped (D20/D21, removed by R.00x) |
| M1.014 | `interpreter/InterpretAdditionalItems.ts`<br>`interpreter/InterpretAdditionalProperties.ts`<br>`interpreter/InterpretAllOf.ts`<br>`interpreter/InterpretAnyOf.ts`<br>`interpreter/InterpretConst.ts`<br>`interpreter/InterpretDependencies.ts`<br>`interpreter/InterpretEnum.ts`<br>`interpreter/InterpretItems.ts`<br>`interpreter/InterpretNot.ts`<br>`interpreter/InterpretOneOf.ts`<br>`interpreter/InterpretOneOfWithAllOf.ts`<br>`interpreter/InterpretOneOfWithProperties.ts`<br>`interpreter/InterpretPatternProperties.ts`<br>`interpreter/InterpretProperties.ts`<br>`interpreter/InterpretThenElse.ts`<br>`interpreter/Interpreter.ts` | 1041 | `test/interpreter/unit/InterpretAdditionalItems.spec.ts`<br>`test/interpreter/unit/InterpretAdditionalProperties.spec.ts`<br>`test/interpreter/unit/InterpretAllOf.spec.ts`<br>`test/interpreter/unit/InterpretAnyOf.spec.ts`<br>`test/interpreter/unit/InterpretConst.spec.ts`<br>`test/interpreter/unit/InterpretDependencies.spec.ts`<br>`test/interpreter/unit/InterpretEnum.spec.ts`<br>`test/interpreter/unit/InterpretItems.spec.ts`<br>`test/interpreter/unit/InterpretNot.spec.ts`<br>`test/interpreter/unit/InterpretOneOf.spec.ts`<br>`test/interpreter/unit/InterpretOneOfWithAllOf.spec.ts`<br>`test/interpreter/unit/interpretOneOfWithProperties.spec.ts`<br>`test/interpreter/unit/interpretPatternProperties.spec.ts`<br>`test/interpreter/unit/InterpretProperties.spec.ts`<br>`test/interpreter/unit/InterpretThenElse.spec.ts`<br>`test/interpreter/unit/Interpreter.spec.ts`<br>`test/interpreter/Intepreter.spec.ts` | `Intepreter.spec.ts.snap` | M1.008, M1.009, M1.010, M1.011, M1.012, M1.013 | done (88/106; 18 discriminator/nullable/const tests deferred to M3.001-003) |
| M1.015 | `models/ProcessorOptions.ts` | 19 | - | - | M1.014 | done (only `interpreter`; `jsonSchema` in M1.018, `openapi`/`asyncapi` in M3) |
| M1.016 | `models/RenderOutput.ts` | 21 | `test/models/RenderOutput.spec.ts` | - | - | done |
| M1.017 | `processors/AbstractInputProcessor.ts` | 11 | - | - | M1.003, M1.015 | done |
| M1.018 | `helpers/CommonModelToMetaModel.ts`<br>`processors/JsonSchemaInputProcessor.ts` | 1315 | `test/helpers/CommonModelToMetaModel.spec.ts`<br>`test/processors/JsonSchemaInputProcessor.spec.ts` | - | M1.002, M1.003, M1.008, M1.009, M1.011, M1.012, M1.013, M1.014, M1.015, M1.017, R.008 | done (CommonModelToMetaModel 31/31 + 3 new; JsonSchemaInputProcessor 17/18 + 5 new: mock-only `Should ignore models which does not have $id` dropped; Q1, Q15 fixed; `$ref` via json-schema-ref-parser-kmp, suspend `processResolvingRefs`) |
| M1.019 | `processors/InputProcessor.ts` | 68 | `test/processors/InputProcessor.spec.ts` | - | M1.003, M1.015, M1.017, M1.018 | done (8/9 adapted: constructor list + non-null default replace `setProcessor`; `no default processor` dropped; AsyncAPI/Swagger/OpenAPI/Avro routing via recording processors until M3; + `processResolvingRefs`) |
| M1.020 | `generators/AbstractGenerator.ts`<br>`generators/AbstractRenderer.ts`<br>`models/Preset.ts`<br>`utils/guards.ts` | 506 | `test/generators/AbstractGenerator.spec.ts`<br>`test/generators/AbstractRenderer.spec.ts` | - | M1.001, M1.002, M1.003, M1.004, M1.005, M1.006, M1.007, M1.015, M1.016, M1.019 | done (AbstractRenderer 12/15 + 3 new: non-string/undefined/null return tests dropped, typed `String` hooks; AbstractGenerator 7/7 adapted + 6 new; `guards.ts`/`PresetWithOptions` dropped, D21 factories) |
| M1.021 | `helpers/Constraints.ts` | 134 | `test/helpers/Constraints.spec.ts` | - | M1.002, M1.005 | done |
| M1.022 | `helpers/MetaModelToConstrained.ts` | 556 | `test/models/ConstrainedMetaModel.spec.ts` (29 tests deferred from M1.005, need `test/TestUtils/TestConstrainer.ts`) | - | M1.001, M1.002, M1.005 | done (deferred ConstrainedMetaModel tests landed with M1.025) |
| M1.023 | `helpers/TypeHelpers.ts` | 146 | `test/helpers/TypeHelpers.spec.ts` | - | M1.001, M1.005 | done |
| M1.024 | `helpers/ConstrainedTypes.ts` | 315 | - | - | M1.001, M1.005, M1.008, M1.022, M1.023 | done |
| M1.025 | `helpers/ConstrainHelpers.ts` | 132 | `test/helpers/ConstrainHelpers.spec.ts` | - | M1.001, M1.002, M1.005, M1.022, M1.023, M1.024 | done |
| M1.026 | `helpers/Splitter.ts` | 159 | `test/helpers/Splitter.spec.ts` | - | M1.002 | done |
| M1.027 | `helpers/FilterHelpers.ts` | 43 | - | - | M1.005 | done |
| M1.028 | `helpers/PresetHelpers.ts` | 21 | - | - | M1.020 | dropped (D20: `hasPreset` unused in upstream src; without `PresetWithOptions` (D21) it is `presets.any { it === p }`) |
| M1.029 | `models/SimplificationOptions.ts` | 7 | - | - | - | done |

## Phase 1b: D20 core refactor (before M1.018, D21)

See `docs/porting/core-design.md` §9. Sequential; each = one commit, green build.

| id | scope | status |
|---|---|---|
| R.001 | drop Partials | done |
| R.002 | sealed MetaModel / ConstrainedMetaModel hierarchies | done |
| R.003 | behavioral interpreter specs (safety net) | done |
| R.004 | typed CommonModel | done |
| R.005 | interpreter on map-contract schemas; delete Draft*Schema, JsPropsObject | done |
| R.006 | trim jscompat | done |
| R.007 | options, logger in options, naming (closes OQ14) | done |
| R.008 | explicitApi + docs | done |

## Phase 2: TypeScript generator

| id | upstream src | loc | specs | snapshots | deps | status |
|---|---|---|---|---|---|---|
| M2.001 | `generators/typescript/Constants.ts`<br>`generators/typescript/TypeScriptConstrainer.ts`<br>`generators/typescript/TypeScriptDependencyManager.ts`<br>`generators/typescript/TypeScriptGenerator.ts`<br>`generators/typescript/TypeScriptObjectRenderer.ts`<br>`generators/typescript/TypeScriptPreset.ts`<br>`generators/typescript/TypeScriptRenderer.ts`<br>`generators/typescript/constrainer/ConstantConstrainer.ts`<br>`generators/typescript/constrainer/EnumConstrainer.ts`<br>`generators/typescript/constrainer/ModelNameConstrainer.ts`<br>`generators/typescript/constrainer/PropertyKeyConstrainer.ts`<br>`generators/typescript/renderers/ClassRenderer.ts`<br>`generators/typescript/renderers/EnumRenderer.ts`<br>`generators/typescript/renderers/InterfaceRenderer.ts`<br>`generators/typescript/renderers/TypeRenderer.ts` | 1309 | `test/generators/typescript/TypeScriptConstrainer.spec.ts`<br>`test/generators/typescript/TypeScriptDependencyManager.spec.ts`<br>`test/generators/typescript/TypeScriptGenerator.spec.ts`<br>`test/generators/typescript/TypeScriptRenderer.spec.ts`<br>`test/generators/typescript/constrainer/ConstantConstrainer.spec.ts`<br>`test/generators/typescript/constrainer/EnumConstrainer.spec.ts`<br>`test/generators/typescript/constrainer/ModelNameConstrainer.spec.ts`<br>`test/generators/typescript/constrainer/PropertyKeyConstrainer.spec.ts` | `TypeScriptGenerator.spec.ts.snap` | - | done |
| M2.002 | `generators/typescript/presets/utils/ExampleFunction.ts`<br>`generators/typescript/presets/utils/MarshalFunction.ts`<br>`generators/typescript/presets/utils/UnmarshalFunction.ts` | 466 | `test/generators/typescript/preset/utils/ExampleFunctions.spec.ts` | - | M2.001 | done |
| M2.003 | `generators/typescript/presets/CommonPreset.ts` | 36 | `test/generators/typescript/preset/ExamplePreset.spec.ts`<br>`test/generators/typescript/preset/MarshallingPreset.spec.ts` | `ExamplePreset.spec.ts.snap`<br>`MarshallingPreset.spec.ts.snap` | M2.001, M2.002 | done |
| M2.004 | `generators/typescript/presets/DescriptionPreset.ts` | 63 | `test/generators/typescript/preset/DescriptionPreset.spec.ts` | `DescriptionPreset.spec.ts.snap` | M2.001 | done |

## Phase 3: input processors

| id | upstream src | loc | specs | snapshots | deps | status |
|---|---|---|---|---|---|---|
| M3.001 | `models/AsyncapiV2Schema.ts` | 169 | `test/models/AsyncapiV2Schema.spec.ts`<br>+ 18 interpreter tests deferred from M1.014 (after M3.001-003) | - | - | dropped (D21: no schema class; semantics = `SchemaDialect.ASYNCAPI` + processor copies in M3.004; toSchema copy specs covered by `AsyncApiInputProcessorTest`; 10/18 deferred interpreter tests ported with ASYNCAPI dialect (AllOf 1, Const 2 (+1 mock-only dropped), Interpreter AsyncapiV2 discriminatorProperty 1, OneOf 2, OneOfWithAllOf 1, OneOfWithProperties 1, Properties 1); left for M3.002/M3.003: Swagger/OpenAPI discriminatorProperty 2, nullable 6) |
| M3.002 | `models/OpenapiV3Schema.ts` | 197 | `test/models/OpenAPIV3Schema.spec.ts` | - | - | dropped (D21: `SchemaDialect.OPENAPI3`; class spec dropped; Interpreter discriminator/nullable specs ported) |
| M3.003 | `models/SwaggerV2Schema.ts` | 161 | `test/models/SwaggerV2Schema.spec.ts` | - | - | dropped (D21: `SchemaDialect.SWAGGER2`; class spec dropped; Interpreter discriminator spec ported) |
| M3.004 | `processors/AsyncAPIInputProcessor.ts` | 453 | `test/processors/AsyncAPIInputProcessor.spec.ts` | `AsyncAPIInputProcessor.spec.ts.snap` | M3.001 | done (AsyncApiInputProcessorTest 22: 13 upstream adapted + 9 new; 2.x, parser-js-document, text/`file://` tests dropped (D3, D1), InputMetaModel snapshots → explicit asserts; Q30–Q33 fixed; asyncapi TS goldens 23/23, AsyncAPI examples 4/4) |
| M3.005 | `models/AvroSchema.ts` | 27 | - | - | - | done (internal map view `input/AvroSchema.kt`, D21) |
| M3.006 | `helpers/AvroToMetaModel.ts` | 415 | `test/helpers/AvroToMetaModel.spec.ts` | - | M3.005 | done (Q50, Q51) |
| M3.007 | `processors/AvroSchemaInputProcessor.ts` | 60 | `test/processors/AvroSchemaInputProcessor.spec.ts` | `AvroSchemaInputProcessor.spec.ts.snap` | M3.006 | done (opt-in D22; goldens `testing/oracle/cases/avro`) |
| M3.008 | `processors/OpenAPIInputProcessor.ts` | 320 | `test/processors/OpenAPIInputProcessor.spec.ts` | `OpenAPIInputProcessor.spec.ts.snap` | M3.002 | done |
| M3.009 | `processors/SwaggerInputProcessor.ts` | 204 | `test/processors/SwaggerInputProcessor.spec.ts` | `SwaggerInputProcessor.spec.ts.snap` | M3.003 | done (Q40) |

## Phase 4: Java, C#, Kotlin

| id | upstream src | loc | specs | snapshots | deps | status |
|---|---|---|---|---|---|---|
| M4.001 | `generators/csharp/Constants.ts` | 145 | - (no C# spec; new `ConstantsTest`) | - | - | done |
| M4.002 | `generators/csharp/CSharpConstrainer.ts`<br>`generators/csharp/CSharpDependencyManager.ts`<br>`generators/csharp/CSharpGenerator.ts`<br>`generators/csharp/CSharpPreset.ts`<br>`generators/csharp/CSharpRenderer.ts`<br>`generators/csharp/constrainer/ConstantConstrainer.ts`<br>`generators/csharp/constrainer/EnumConstrainer.ts`<br>`generators/csharp/constrainer/ModelNameConstrainer.ts`<br>`generators/csharp/constrainer/PropertyKeyConstrainer.ts`<br>`generators/csharp/renderers/ClassRenderer.ts`<br>`generators/csharp/renderers/EnumRenderer.ts`<br>`generators/csharp/renderers/RecordRenderer.ts` | 1253 | `test/generators/csharp/CSharpConstrainer.spec.ts`<br>`test/generators/csharp/CSharpGenerator.spec.ts`<br>`test/generators/csharp/CSharpRenderer.spec.ts`<br>`test/generators/csharp/constrainer/EnumConstrainer.spec.ts`<br>`test/generators/csharp/constrainer/ModelNameConstrainer.spec.ts`<br>`test/generators/csharp/constrainer/PropertyKeyConstrainer.spec.ts` | `CSharpGenerator.spec.ts.snap`<br>`CSharpRenderer.spec.ts.snap` | M4.001 | done (Q60, Q61; `CSharpGoldensTest`, cases `testing/oracle/cases/csharp`; new `ConstantConstrainerTest`) |
| M4.003 | `generators/csharp/presets/CommonPreset.ts` | 95 | `test/generators/csharp/presets/CommonPreset.spec.ts` | `CommonPreset.spec.ts.snap` | M4.002 | done |
| M4.004 | `generators/csharp/presets/JsonSerializerPreset.ts` | 294 | `test/generators/csharp/presets/JsonSerializerPreset.spec.ts` | `JsonSerializerPreset.spec.ts.snap` | M4.002 | done (Q60 in deserializer) |
| M4.005 | `generators/csharp/presets/NewtonsoftSerializerPreset.ts` | 208 | `test/generators/csharp/presets/NewtonsoftSerializerPreset.spec.ts` | `NewtonsoftSerializerPreset.spec.ts.snap` | M4.002 | done (Q3 fixed expectation; `enforceRequired` = `CSharpNewtonsoftSerializerPresetOptions`) |
| M4.006 | `generators/java/Constants.ts` | 63 | - | - | - | done (no Java Constants spec; new `ConstantsTest`) |
| M4.007 | `generators/java/JavaDefaultRendererUtil.ts` | 49 | - | - | - | done (covered by M4.008 specs/goldens) |
| M4.008 | `generators/java/JavaConstrainer.ts`<br>`generators/java/JavaDependencyManager.ts`<br>`generators/java/JavaGenerator.ts`<br>`generators/java/JavaImportUtils.ts`<br>`generators/java/JavaPreset.ts`<br>`generators/java/JavaRenderer.ts`<br>`generators/java/constrainer/ConstantConstrainer.ts`<br>`generators/java/constrainer/EnumConstrainer.ts`<br>`generators/java/constrainer/ModelNameConstrainer.ts`<br>`generators/java/constrainer/PropertyKeyConstrainer.ts`<br>`generators/java/renderers/ClassRenderer.ts`<br>`generators/java/renderers/EnumRenderer.ts`<br>`generators/java/renderers/RecordRenderer.ts`<br>`generators/java/renderers/UnionRenderer.ts` | 1833 | `test/generators/java/JavaConstrainer.spec.ts`<br>`test/generators/java/JavaDependencyManager.spec.ts`<br>`test/generators/java/JavaGenerator.spec.ts`<br>`test/generators/java/JavaRenderer.spec.ts`<br>`test/generators/java/constrainer/ConstantConstrainer.spec.ts`<br>`test/generators/java/constrainer/EnumConstrainer.spec.ts`<br>`test/generators/java/constrainer/ModelNameConstrainer.spec.ts`<br>`test/generators/java/constrainer/PropertyKeyConstrainer.spec.ts` | `JavaGenerator.spec.ts.snap` | M4.006, M4.007 | done (Q71; `JavaGoldensTest`, cases `testing/oracle/cases/java`; specs on 3.x `{schema}` payloads: Q30) |
| M4.009 | `generators/java/presets/CommonPreset.ts` | 239 | `test/generators/java/presets/CommonPreset.spec.ts` | `CommonPreset.spec.ts.snap` | M4.008 | done (Q70) |
| M4.010 | `generators/java/presets/ConstraintsPreset.ts` | 122 | `test/generators/java/presets/ConstraintsPreset.spec.ts` | `ConstraintsPreset.spec.ts.snap` | M4.008 | done (Q72) |
| M4.011 | `generators/java/presets/DescriptionPreset.ts` | 59 | `test/generators/java/presets/DescriptionPreset.spec.ts` | `DescriptionPreset.spec.ts.snap` | M4.008 | done (Q73) |
| M4.012 | `generators/java/presets/JacksonPreset.ts` | 228 | `test/generators/java/presets/JacksonPreset.spec.ts` | `JacksonPreset.spec.ts.snap` | M4.008 | done |
| M4.013 | `generators/kotlin/Constants.ts` | 58 | `test/generators/kotlin/Constants.spec.ts` | - | - | done |
| M4.014 | `generators/kotlin/KotlinConstrainer.ts`<br>`generators/kotlin/KotlinDependencyManager.ts`<br>`generators/kotlin/KotlinGenerator.ts`<br>`generators/kotlin/KotlinPreset.ts`<br>`generators/kotlin/KotlinRenderer.ts`<br>`generators/kotlin/constrainer/ConstantConstrainer.ts`<br>`generators/kotlin/constrainer/EnumConstrainer.ts`<br>`generators/kotlin/constrainer/ModelNameConstrainer.ts`<br>`generators/kotlin/constrainer/PropertyKeyConstrainer.ts`<br>`generators/kotlin/renderers/ClassRenderer.ts`<br>`generators/kotlin/renderers/EnumRenderer.ts` | 920 | `test/generators/kotlin/KotlinConstrainer.spec.ts`<br>`test/generators/kotlin/KotlinDependencyManager.spec.ts`<br>`test/generators/kotlin/KotlinGenerator.spec.ts`<br>`test/generators/kotlin/KotlinRenderer.spec.ts`<br>`test/generators/kotlin/constrainer/EnumConstrainer.spec.ts`<br>`test/generators/kotlin/constrainer/ModelNameConstrainer.spec.ts`<br>`test/generators/kotlin/constrainer/PropertyKeyConstrainer.spec.ts` | `KotlinGenerator.spec.ts.snap` | M4.013 | done |
| M4.015 | `generators/kotlin/presets/ConstraintsPreset.ts` | 156 | `test/generators/kotlin/presets/ConstraintsPreset.spec.ts` | `ConstraintsPreset.spec.ts.snap` | M4.014 | done |
| M4.016 | `generators/kotlin/presets/DescriptionPreset.ts` | 64 | `test/generators/kotlin/presets/DescriptionPreset.spec.ts` | `DescriptionPreset.spec.ts.snap` | M4.014 | done |

## Phase 5: remaining languages

| id | upstream src | loc | specs | snapshots | deps | status |
|---|---|---|---|---|---|---|
| M5.003 | `generators/dart/Constants.ts` | 75 | - (no Dart spec) | - | - | done |
| M5.004 | `generators/dart/DartConstrainer.ts`<br>`generators/dart/DartDependencyManager.ts`<br>`generators/dart/DartGenerator.ts`<br>`generators/dart/DartPreset.ts`<br>`generators/dart/DartRenderer.ts`<br>`generators/dart/constrainer/ConstantConstrainer.ts`<br>`generators/dart/constrainer/EnumConstrainer.ts`<br>`generators/dart/constrainer/ModelNameConstrainer.ts`<br>`generators/dart/constrainer/PropertyKeyConstrainer.ts`<br>`generators/dart/renderers/ClassRenderer.ts`<br>`generators/dart/renderers/EnumRenderer.ts` | 838 | `test/generators/dart/DartConstrainer.spec.ts`<br>`test/generators/dart/DartGenerator.spec.ts`<br>`test/generators/dart/DartRenderer.spec.ts`<br>`test/generators/dart/constrainer/EnumConstrainer.spec.ts`<br>`test/generators/dart/constrainer/ModelNameConstrainer.spec.ts`<br>`test/generators/dart/constrainer/PropertyKeyConstrainer.spec.ts` | `DartGenerator.spec.ts.snap` | M5.003 | done |
| M5.005 | `generators/dart/presets/JsonSerializablePreset.ts` | 41 | `test/generators/dart/presets/JsonPreset.spec.ts` | `JsonPreset.spec.ts.snap` | M5.004 | done |
| M5.001 | `generators/cplusplus/Constants.ts` | 117 | - | - | - | done |
| M5.002 | `generators/cplusplus/CplusplusConstrainer.ts`<br>`generators/cplusplus/CplusplusDependencyManager.ts`<br>`generators/cplusplus/CplusplusGenerator.ts`<br>`generators/cplusplus/CplusplusPreset.ts`<br>`generators/cplusplus/CplusplusRenderer.ts`<br>`generators/cplusplus/constrainer/ConstantConstrainer.ts`<br>`generators/cplusplus/constrainer/EnumConstrainer.ts`<br>`generators/cplusplus/constrainer/ModelNameConstrainer.ts`<br>`generators/cplusplus/constrainer/PropertyKeyConstrainer.ts`<br>`generators/cplusplus/renderers/ClassRenderer.ts`<br>`generators/cplusplus/renderers/EnumRenderer.ts` | 866 | `test/generators/cplusplus/CplusplusConstrainer.spec.ts`<br>`test/generators/cplusplus/CplusplusGenerator.spec.ts`<br>`test/generators/cplusplus/constrainer/ConstantConstrainer.spec.ts`<br>`test/generators/cplusplus/constrainer/EnumConstrainer.spec.ts`<br>`test/generators/cplusplus/constrainer/ModelNameConstrainer.spec.ts`<br>`test/generators/cplusplus/constrainer/PropertyKeyConstrainer.spec.ts` | `CplusplusGenerator.spec.ts.snap` | M5.001 | done |
| M5.006 | `generators/go/Constants.ts` | 37 | `test/generators/go/Constants.spec.ts` | - | - | done |
| M5.007 | `generators/go/GoConstrainer.ts`<br>`generators/go/GoDependencyManager.ts`<br>`generators/go/GoGenerator.ts`<br>`generators/go/GoPreset.ts`<br>`generators/go/GoRenderer.ts`<br>`generators/go/constrainer/ConstantConstrainer.ts`<br>`generators/go/constrainer/EnumConstrainer.ts`<br>`generators/go/constrainer/ModelNameConstrainer.ts`<br>`generators/go/constrainer/PropertyKeyConstrainer.ts`<br>`generators/go/renderers/EnumRenderer.ts`<br>`generators/go/renderers/StructRenderer.ts`<br>`generators/go/renderers/UnionRenderer.ts` | 1061 | `test/generators/go/GoConstrainer.spec.ts`<br>`test/generators/go/GoGenerator.spec.ts`<br>`test/generators/go/GoRenderer.spec.ts`<br>`test/generators/go/constrainer/EnumConstrainer.spec.ts`<br>`test/generators/go/constrainer/ModelNameConstrainer.spec.ts`<br>`test/generators/go/constrainer/PropertyKeyConstrainer.spec.ts` | `GoGenerator.spec.ts.snap`<br>`GoRenderer.spec.ts.snap` | M5.006 | done |
| M5.008 | `generators/go/presets/CommonPreset.ts` | 79 | `test/generators/go/presets/CommonPreset.spec.ts` | `CommonPreset.spec.ts.snap` | M5.007 | done |
| M5.009 | `generators/go/presets/DescriptionPreset.ts` | 43 | `test/generators/go/presets/DescriptionPreset.spec.ts` | `DescriptionPreset.spec.ts.snap` | M5.007 | done |
| M5.010 | `generators/javascript/Constants.ts` | 209 | - | - | - | done (pulled forward by M2.001) |
| M5.011 | `generators/javascript/JavaScriptConstrainer.ts`<br>`generators/javascript/JavaScriptDependencyManager.ts`<br>`generators/javascript/JavaScriptGenerator.ts`<br>`generators/javascript/JavaScriptPreset.ts`<br>`generators/javascript/JavaScriptRenderer.ts`<br>`generators/javascript/constrainer/ConstantConstrainer.ts`<br>`generators/javascript/constrainer/EnumConstrainer.ts`<br>`generators/javascript/constrainer/ModelNameConstrainer.ts`<br>`generators/javascript/constrainer/PropertyKeyConstrainer.ts`<br>`generators/javascript/renderers/ClassRenderer.ts` | 668 | `test/generators/javascript/JavaScriptConstrainer.spec.ts`<br>`test/generators/javascript/JavaScriptGenerator.spec.ts`<br>`test/generators/javascript/JavaScriptRenderer.spec.ts`<br>`test/generators/javascript/constrainer/EnumConstrainer.spec.ts`<br>`test/generators/javascript/constrainer/ModelNameConstrainer.spec.ts`<br>`test/generators/javascript/constrainer/PropertyKeyConstrainer.spec.ts` | `JavaScriptGenerator.spec.ts.snap` | M5.010 | done |
| M5.012 | `generators/javascript/presets/utils/ExampleFunction.ts` | 69 | `test/generators/javascript/preset/utils/ExampleFunctions.spec.ts` | - | - | done (Q140) |
| M5.013 | `generators/javascript/presets/CommonPreset.ts` | 192 | `test/generators/javascript/preset/ExamplePreset.spec.ts`<br>`test/generators/javascript/preset/MarshallingPreset.spec.ts` | `ExamplePreset.spec.ts.snap`<br>`MarshallingPreset.spec.ts.snap` | M5.011, M5.012 | done (Q141 kept) |
| M5.014 | `generators/php/Constants.ts` | 83 | `test/generators/php/Constants.spec.ts` | - | - | done |
| M5.015 | `generators/php/PhpConstrainer.ts`<br>`generators/php/PhpDependencyManager.ts`<br>`generators/php/PhpGenerator.ts`<br>`generators/php/PhpPreset.ts`<br>`generators/php/PhpRenderer.ts`<br>`generators/php/constrainer/ConstantConstrainer.ts`<br>`generators/php/constrainer/EnumConstrainer.ts`<br>`generators/php/constrainer/ModelNameConstrainer.ts`<br>`generators/php/constrainer/PropertyKeyConstrainer.ts`<br>`generators/php/renderers/ClassRenderer.ts`<br>`generators/php/renderers/EnumRenderer.ts` | 827 | `test/generators/php/PhpConstrainer.spec.ts`<br>`test/generators/php/PhpGenerator.spec.ts`<br>`test/generators/php/PhpRenderer.spec.ts`<br>`test/generators/php/constrainer/ConstantConstrainer.spec.ts`<br>`test/generators/php/constrainer/EnumConstrainer.spec.ts`<br>`test/generators/php/constrainer/ModelNameConstrainer.spec.ts`<br>`test/generators/php/constrainer/PropertyKeyConstrainer.spec.ts` | `PhpGenerator.spec.ts.snap` | M5.014 | done |
| M5.016 | `generators/php/presets/DescriptionPreset.ts` | 41 | `test/generators/php/presets/DescriptionPreset.spec.ts` | `DescriptionPreset.spec.ts.snap` | M5.015 | done |
| M5.017 | `generators/php/presets/JsonSerializablePreset.ts` | 92 | `test/generators/php/presets/JsonSerializablePreset.spec.ts` | `JsonSerializablePreset.spec.ts.snap` | M5.015 | done |
| M5.018 | `generators/python/Constants.ts` | 50 | `test/generators/python/Constants.spec.ts` | - | - | done |
| M5.019 | `generators/python/PythonConstrainer.ts`<br>`generators/python/PythonDependencyManager.ts`<br>`generators/python/PythonGenerator.ts`<br>`generators/python/PythonPreset.ts`<br>`generators/python/PythonRenderer.ts`<br>`generators/python/constrainer/ConstantConstrainer.ts`<br>`generators/python/constrainer/EnumConstrainer.ts`<br>`generators/python/constrainer/ModelNameConstrainer.ts`<br>`generators/python/constrainer/PropertyKeyConstrainer.ts`<br>`generators/python/presets/Pydantic.ts`<br>`generators/python/presets/PythonAttrsPreset.ts`<br>`generators/python/presets/PythonDataClassPreset.ts`<br>`generators/python/renderers/ClassRenderer.ts`<br>`generators/python/renderers/EnumRenderer.ts` | 1255 | `test/generators/python/PythonConstrainer.spec.ts`<br>`test/generators/python/PythonDependencyManager.spec.ts`<br>`test/generators/python/PythonGenerator.spec.ts`<br>`test/generators/python/PythonRenderer.spec.ts`<br>`test/generators/python/constrainer/ConstantConstrainer.spec.ts`<br>`test/generators/python/constrainer/EnumConstrainer.spec.ts`<br>`test/generators/python/constrainer/ModelNameConstrainer.spec.ts`<br>`test/generators/python/constrainer/PropertyKeyConstrainer.spec.ts`<br>`test/generators/python/presets/Pydantic.spec.ts`<br>`test/generators/python/presets/PythonDataclassPreset.test.ts`<br>`test/generators/python/presets/PythonAttrsPreset.test.ts` | `PythonGenerator.spec.ts.snap`<br>`Pydantic.spec.ts.snap` | M5.018 | done |
| M5.020 | `generators/python/presets/JsonSerializer.ts` | 28 | `test/generators/python/presets/JsonSerializer.spec.ts` | `JsonSerializer.spec.ts.snap` | M5.019 | done |
| M5.021 | `generators/rust/Constants.ts` | 69 | `test/generators/rust/Constants.spec.ts` | - | - | done |
| M5.022 | `generators/rust/RustConstrainer.ts`<br>`generators/rust/RustDependencyManager.ts`<br>`generators/rust/RustGenerator.ts`<br>`generators/rust/RustPreset.ts`<br>`generators/rust/RustRenderer.ts`<br>`generators/rust/constrainer/ConstantConstrainer.ts`<br>`generators/rust/constrainer/EnumConstrainer.ts`<br>`generators/rust/constrainer/ModelNameConstrainer.ts`<br>`generators/rust/constrainer/PropertyKeyConstrainer.ts`<br>`generators/rust/renderers/EnumRenderer.ts`<br>`generators/rust/renderers/PackageRenderer.ts`<br>`generators/rust/renderers/StructRenderer.ts`<br>`generators/rust/renderers/TupleRenderer.ts`<br>`generators/rust/renderers/UnionRenderer.ts` | 1746 | `test/generators/rust/RustConstrainer.spec.ts`<br>`test/generators/rust/RustGenerator.spec.ts`<br>`test/generators/rust/RustRenderer.spec.ts`<br>`test/generators/rust/constrainer/EnumConstrainer.spec.ts`<br>`test/generators/rust/constrainer/ModelNameConstrainer.spec.ts`<br>`test/generators/rust/constrainer/PropertyKeyConstrainer.spec.ts` | `RustGenerator.spec.ts.snap` | M5.021 | done |
| M5.023 | `generators/rust/presets/CommonPreset.ts` | 168 | `test/generators/rust/presets/CommonPreset.spec.ts` | `CommonPreset.spec.ts.snap` | M5.022 | done |
| M5.024 | `generators/scala/Constants.ts` | 51 | `test/generators/scala/Constants.spec.ts` | - | - | done |
| M5.025 | `generators/scala/ScalaConstrainer.ts`<br>`generators/scala/ScalaDependencyManager.ts`<br>`generators/scala/ScalaGenerator.ts`<br>`generators/scala/ScalaPreset.ts`<br>`generators/scala/ScalaRenderer.ts`<br>`generators/scala/constrainer/ConstantConstrainer.ts`<br>`generators/scala/constrainer/EnumConstrainer.ts`<br>`generators/scala/constrainer/ModelNameConstrainer.ts`<br>`generators/scala/constrainer/PropertyKeyConstrainer.ts`<br>`generators/scala/renderers/ClassRenderer.ts`<br>`generators/scala/renderers/EnumRenderer.ts` | 951 | `test/generators/scala/ScalaConstrainer.spec.ts`<br>`test/generators/scala/ScalaGenerator.spec.ts`<br>`test/generators/scala/ScalaRenderer.spec.ts` | `ScalaGenerator.spec.ts.snap` | M5.024 | done |
| M5.026 | `generators/scala/presets/DescriptionPreset.ts` | 64 | `test/generators/scala/presets/DescriptionPreset.spec.ts` | `DescriptionPreset.spec.ts.snap` | M5.025 | done |

## Phase 6: file output (expect/actual)

| id | upstream src | loc | specs | snapshots | deps | status |
|---|---|---|---|---|---|---|
| M6.001 | `generators/AbstractFileGenerator.ts` | 15 | - | - | - | done |
| M6.002 | `helpers/FileHelpers.ts` | 68 | `test/helpers/FileHelpers.spec.ts`<br>`test/generators/FileGenerators.spec.ts` | `FileGenerators.spec.ts.snap` | - | done |
| M6.003 | `generators/cplusplus/CplusplusFileGenerator.ts` | 46 | - | - | M6.001, M6.002 | done |
| M6.004 | `generators/csharp/CSharpFileGenerator.ts` | 45 | - | - | M6.001, M6.002 | done |
| M6.005 | `generators/dart/DartFileGenerator.ts` | 44 | - | - | M6.001, M6.002 | done |
| M6.006 | `generators/go/GoFileGenerator.ts` | 42 | - | - | M6.001, M6.002 | done |
| M6.007 | `generators/java/JavaFileGenerator.ts` | 44 | - | - | M6.001, M6.002 | done |
| M6.008 | `generators/javascript/JavaScriptFileGenerator.ts` | 47 | - | - | M6.001, M6.002 | done |
| M6.009 | `generators/kotlin/KotlinFileGenerator.ts` | 44 | - | - | M6.001, M6.002 | done |
| M6.010 | `generators/php/PhpFileGenerator.ts` | 47 | - | - | M6.001, M6.002 | done |
| M6.011 | `generators/python/PythonFileGenerator.ts` | 44 | - | - | M6.001, M6.002 | done |
| M6.012 | `generators/rust/RustFileGenerator.ts` | 82 | - | - | M6.001, M6.002 | done |
| M6.013 | `generators/scala/ScalaFileGenerator.ts` | 44 | - | - | M6.001, M6.002 | done |
| M6.014 | `generators/typescript/TypeScriptFileGenerator.ts` | 43 | - | - | M6.002 | done |
| M6.015 | - (Java API, D9: `@JvmOverloads`, `<Lang>Presets`/`<Lang>Constrainers` facades, `ModelinaBlocking`) | - | - | - | M6.001..M6.014 | done |
| M6.016 | - (Java builders, D9: `X.builder()`/`toBuilder()` on options, preset options/hooks, constraint steps, `TypeMapping`/`Constraints`, parser options) | - | - | - | M6.015 | done |

## Phase 7: native

Deferred (D23): not in first delivery.

# CLI + generator (docs/porting/cli-port.md, D24–D41)

Same rules: lowest id `todo` with `deps` done; one task per commit `port(<id>): ...` / `feat(<id>): ...`. Phases J ∥ C1, then per D41.

## Phase J: js-interpreter-kmp (D38) — moved to external project (D42)

J.007–J.018 continue in the external repo (`io.zenwave360.js:js-interpreter-kmp`). J.001–J.006 stay here until it publishes; then task J.R removes the module.

| id | task | upstream | deps | status |
|---|---|---|---|---|
| J.001 | module skeleton; pin karate-v2 `karate-js` + test262 in fetch-upstream; test262 runner + pinned subset list (spike: syntax scope) | `karate-js/`, `karate-js-test262/` | - | done |
| J.002 | lexer, hand-written (`JsLexer` 1047, `BaseLexer` 155, `Token` 126, `TokenType` 202, `TokenBuffer` 209, `ParserException` 36; `common/Resource` → `Source`) + `JsLexerTest` | `parser/{JsLexer,BaseLexer,Token,TokenType,TokenBuffer,ParserException}` | J.001 | done |
| J.003 | parser infra + AST: nodes, node types, base parser (token cursor, ASI, line-terminator checks), recoverable errors, hints (~1.3k) | `parser/{Node,NodeType,BaseParser,SyntaxError,AsiHint,StrayQuoteHint}` | J.002 | done |
| J.004 | JS parser: statements/expressions, early errors, strict mode; class/async/generator syntax → SyntaxError (out); untagged template with invalid escape (`cookTemplate` null) → SyntaxError (3.3k) + `JsParserTest`, `ParserExceptionTest` | `parser/JsParser` | J.003 | done |
| J.005 | value + object model: primitives, `undefined`, property slots (data/accessor, attributes), slot table, prototypes (~3k) + `SimpleObjectTest`, object-model parts of `JsObjectTest` | `js/{JsValue,JsPrimitive,JsUndefined,ObjectLike,JsObject,PropertySlot,DataSlot,AccessorSlot,SlotTable,Prototype,SimpleObject,KeyValue,JsLazy}` (`SlotTable` = frame-slot analysis over the AST: moved to J.007) | J.002 | done |
| J.006 | conversions + operators (ToPrimitive/ToNumber/ToString, equality, relational, arithmetic, number literal values) and property access (~3k) + `TermsTest`, `TermsKindTest` | `js/{Terms,PropertyAccess}` | J.005 | done |
| J.007 | contexts, scopes, bindings (TDZ, var/let/const, call info, completions) (~2.2k) + `BindingsTest`, `ContextLocalVariablesTest`, `SlotFrameTest` | `js/{Context,ContextScope,CoreContext,Bindings,BindingSlot,BindingsStore,BindScope,BindType,LexicalScope,ScopeEntry,CallInfo,Args,ExitResult,ExitType,FlowControlSignal,SlotTable}` | J.006 | moved (D42) |
| J.008 | tree-walking interpreter + functions/closures, iteration protocol (~4.9k) + `JsFunctionTest`, `ProgramFrameTest`, `TryFinallyCompletionTest`, `AbruptCompletionShortCircuitTest` | `js/{Interpreter,JsFunction,JsFunctionNode,JsCallable,JsInvokable,JsBuiltinMethod,JsConstructor,JsFunctionWrapper,IterUtils,JsIterator}` | J.004, J.007 | moved (D42) |
| J.009 | engine + global object + errors: `JsEngine` (eval, `errorName`), step/time budget, globals (`parseInt`, URI functions, `isNaN`, ...), Error hierarchy (~2.1k) + `EngineTest`, `EngineExceptionTest`, `EvalTest`, `JsGlobalsTest`, `SpecPinTest` (in-scope parts) | `js/{Engine,EngineException,EngineInterruptedException,EngineTimeoutException,ContextRoot,JsGlobalThis,JsError,JsErrorConstructor,JsErrorPrototype,JsErrorException}` | J.008 | moved (D42) |
| J.010 | builtins Object + Function (+ string-keyed well-known symbol stand-ins) (~1.6k) + `JsObjectTest` | `js/{JsObjectConstructor,JsObjectPrototype,JsFunctionConstructor,JsFunctionPrototype,JsSymbol}` | J.009 | moved (D42) |
| J.011 | builtins Array (+ `groupBy`) (~3.1k) + `JsArrayTest` | `js/{JsArray,JsArrayConstructor,JsArrayPrototype,GroupByImpl}` | J.009 | moved (D42) |
| J.012 | builtins String, Number, Boolean (~1.7k) + `JsStringTest`, `JsNumberTest`, `JsBooleanTest`, `JsScalarsTest` | `js/{JsString,JsStringConstructor,JsStringPrototype,JsNumber,JsNumberConstructor,JsNumberPrototype,JsBoolean,JsBooleanConstructor,JsBooleanPrototype,JsScalars}` | J.009 | moved (D42) |
| J.013 | builtins Math + JSON (own JSON parser) (~1.1k) + `JsMathTest`, `JsJsonTest`, `JsonParserTest`, `JsonParserSpanTest`, `JsonEdgeCaseTest` | `js/{JsMath,JsJson,JsonParser,JsonSpan}` | J.009 | moved (D42) |
| J.014 | builtin RegExp: JS pattern → Kotlin Regex under D15 (same on JVM/JS), flags/`lastIndex`/unicode explicit (~0.7k) + `JsRegexTest` | `js/{JsRegex,JsRegexConstructor,JsRegexPrototype}` | J.012 | moved (D42) |
| J.015 | builtin Date on kotlinx-datetime (~1.5k) + `JsDateTest` | `js/{JsDate,JsDateConstructor,JsDatePrototype,JsDateValue}` | J.009 | moved (D42) |
| J.016 | builtins Map + Set (+ iterators) (~1.1k) + `JsMapSetTest` | `js/{JsMap,JsMapConstructor,JsMapPrototype,JsSet,JsSetConstructor,JsSetPrototype}` | J.009 | moved (D42) |
| J.017 | host bridge: live views of Kotlin maps/lists/functions, cycle-safe, sandbox; public API (replaces Java interop, dropped; behaviors from `ExternalBridgeTest`/`SimpleObjectTest` where host-neutral) | `js/{ExternalBridge,ExternalAccess,JavaCallable,JavaInvokable,JavaObject,JavaType,JavaUtils,JsJava}` (~1.1k, dropped) | J.010, J.011 | moved (D42) |
| J.018 | pinned test262 subset green on JVM + JS (`js-interpreter-kmp/test262-subset.txt`, `-Ptest262.strict` on by default) | `karate-js-test262/` | J.010–J.017 | moved (D42) |

Phase J notes (karate v2.1.4, `karate-js/src/main/java/io/karatelabs/`; sizes = `wc -l`):
- J.005–J.009 are mutually dependent upstream (Java cycles): port in order, forward references as `internal` stubs filled by the later task.
- Excluded (not ported, test262 subset excludes them, OQ21/D38): async/Promise on virtual threads `js/{AsyncActivation,AsyncJob,AsyncScope,AsyncSupport,AsyncToken,JsPromise,JsPromiseConstructor,JsPromisePrototype,JsRejectionException}`; generators `js/{GeneratorActivation,JsGenerator,JsGeneratorPrototype}`; BigInt `js/{JsBigInt,JsBigIntConstructor,JsBigIntPrototype}` (lexer still emits `BIGINT`; J.004/J.006 reject); class private elements `js/{PrivateAccess,PrivateEnv,PrivateName}` (class syntax out); `js/JsReflect`; `js/{JsWeakMap*,JsWeakSet*}`; binary/web APIs `js/{JsUint8Array,JsBinaryValue,JsTextEncoder,JsTextDecoder,JsStructuredClone,JsPerformance}`; I/O `js/JsConsole` (sandbox; host may inject a logger via J.017); debugger hooks `js/{ContextListener,Event,EventType,BindEvent,DebugPointFactory,RunInterceptor}`; `common/*` (Resource, FileUtils, Xml, KarateLifecycle, ...); Gherkin token types in `parser/TokenType`.
- Upstream tests not ported: `JsAsyncAwaitTest`, `JsAsyncConcurrencyTest`, `JsPromiseTest`, `JsGeneratorTest`, `JsBigIntTest`, `JsClassTest`, `JsSymbolTest`, `JsWeakMapSetTest`, `JsJavaInteropTest`, `EngineConcurrencyTest`, `InterruptTest` (→ J.009 budget tests), `HostCallThrowTest` (→ J.017), `ContextEventsTest`, `TokenCacheTest` (memoization; text stability in J.002), benchmarks (`parser/*Benchmark`, `NodeSizeAnalysis`), `common/*Test`.

## Phase H: handlebars-kmp (D37)

| id | task | upstream | deps | status |
|---|---|---|---|---|
| H.001 | module skeleton; pin handlebars.js 4.x + mustache spec; spec-suite runner | handlebars.js `spec/`, mustache `specs/*.yml` | - | done |
| H.002 | tokenizer + parser (AST, whitespace control) | `lib/handlebars/compiler/{parser,whitespace-control,helpers}` | H.001 | done |
| H.003 | runtime: mustaches, blocks, inverse/else, `@data`, partials, subexpressions, escaping | `lib/handlebars/{runtime,compiler/compiler}` | H.002 | done |
| H.004 | built-in helpers `if`, `unless`, `each`, `with`, `lookup`, `log` | `lib/handlebars/helpers/` | H.003 | done |
| H.005 | suites green on JVM + JS | | H.004 | done |

## Phase C1: CLI base

| id | task | upstream | deps | status |
|---|---|---|---|---|
| C.001 | pin cli/bundler/optimizer/diff/@asyncapi/specs; `testing/oracle/cli` harness + case format | `.upstream/cli` | - | done |
| C.002 | clikt skeleton, base command, `ApplicationError` + exit codes, `--json`, JVM/JS mains; full flag mapping table in cli-port.md (D24, D27) | `src/apps/cli/internal/base.ts`, `src/errors/*`, `error-mapper.ts` | C.001 | done |
| C.003 | input resolution (file/URL/context/fallback/stdin), auth + proxy on all fetches, context/auth stores (D30) | `src/domains/models/{SpecificationFile,Context}.ts`, `utils/proxy.ts`, `services/config.service.ts` | C.002 | done |
| C.004 | `config context *`, `config auth add`, `config versions`, `config analytics` no-op (D32) | `src/apps/cli/commands/config/**` | C.003 | done |
| C.005 | Modelina declarative config + built-in preset registry (asyncapi-modelina, D29) | modelina-cli `generateModels` | - | done |
| C.006 | `generate models` (aliases, `--config/--preset/--option`, stdout) | `commands/generate/models.ts`, `flags/generate/models.flags.ts` | C.003, C.005 | done |
| C.007 | `format`, `pretty` | `commands/{format,pretty}.ts` | C.003 | done |
| C.008 | `new file` | `commands/new/file.ts` | C.002 | done |

## Phase C2: validate

| id | task | upstream | deps | status |
|---|---|---|---|---|
| C.009 | spike: json-schema-validator-objects draft-07 on vendored `@asyncapi/specs` schemas + D11 corpus vs parser-js pointers (OQ19: library OK, 248/249 exact) | parser-js `src/ruleset/` | C.001 | done |
| C.010 | parser `validate()` (D28, OQ19 plan): `json-schema-validator-objects` 0.5.5 → commonMain dep; schemas 2.0.0–3.1.0 generated into Kotlin (minified, chunked string consts, lazy per version); move spike `SpecSchemaValidator` (lazy cycle-breaking element wrapper, Ajv/Spectral pointer emulation, `$ref` location mapping) to commonMain; load/`invalid-ref`/`is-asyncapi` diagnostics; parity test = `testing/oracle/parser/validate-goldens` (C.009) on (source, pointer, severity) | parser-js `asyncapi-document-resolved/-unresolved`, `validate.ts` | C.009 | done |
| C.011 | `validate` command (stylish/json, fail-severity, save-output, exit codes) | `commands/validate.ts`, `services/validation.service.ts` | C.003, C.010 | done |

## Phase G1: generator engine

| id | task | upstream | deps | status |
|---|---|---|---|---|
| G.001 | JSONPath in asyncapi-parser (D35) | ZenWave `dsl-kotlin` `JSONPath` + `JSONPathTest` | - | done |
| G.002 | module `asyncapi-generator`; semantic helpers (role × action, services by tag, operation messages, reply, filters) | ZenWave `AbstractAsyncapiGenerator` | G.001 | done |
| G.003 | manifest model, validation, options resolution (D36) | ZenWave `@DocumentedOption` | G.002 | done |
| G.004 | slot walker + rendering (`target`, `when`, `overwrite`, non-`.hbs` copy) + `models` via Modelina | ZenWave `generateTemplateOutput` | G.003, H.005, C.005 | done |
| G.005 | built-in helper library (casing, JSONPath, imports, Modelina type names) | ZenWave `AsyncapiHandlebarsHelpers` | G.004 | done |
| G.006 | set loaders (built-in, dir, zip, https, git) + cache | | G.003, C.003 | done |
| G.007 | `generate fromTemplate`, `new template`, `generate client` error (D40) | `commands/generate/fromTemplate.ts`, `commands/new/template.ts` | G.004, G.006, C.002 | done |
| G.008 | example SDK template set (test fixture) + end-to-end tests | ZenWave `SpringCloudStreamTemplates` | G.005, G.007 | done |

## Phase G2/G3/G4: built-in sets, script helpers

| id | task | upstream | deps | status |
|---|---|---|---|---|
| G.009 | `sampleOf` = openapi-sampler port + goldens | openapi-sampler | G.005 | done |
| G.010 | `markdown` set + goldens on D11 corpus | markdown-template 2.0.0 | G.008, G.009 | done |
| G.011 | `html` set + vendored react-component standalone bundle; smoke (own module `asyncapi-generator-html`: `HtmlTemplateSet.register` + `HELPERS`, keeps the ~3 MB bundle out of `asyncapi-generator`) | html-template 3.5.6 | G.008 | done |
| G.012 | script helpers: `helpers/*.js` via external `io.zenwave360.js:js-interpreter-kmp` (D42), `--trust-template-scripts` (D38) | | G.008, published js-interpreter-kmp | done |
| J.R | remove module `js-interpreter-kmp` (+ Q200–Q239 rows, test262 pins) once the external artifact is published (D42) | | published js-interpreter-kmp | done |

## Phase C3/C4: bundle, optimize, diff

| id | task | upstream | deps | status |
|---|---|---|---|---|
| C.012 | parser `bundle()` + oracle | `@asyncapi/bundler` | C.001 | done |
| C.013 | `bundle` command | `commands/bundle.ts` | C.003, C.012 | done |
| C.014 | module `asyncapi-tools` + optimize | `@asyncapi/optimizer` | C.001 | done |
| C.015 | diff (same rule table, overrides) | `@asyncapi/diff` | C.014 | done |
| C.016 | `optimize`, `diff` commands | `commands/{optimize,diff}.ts` | C.003, C.014, C.015 | done |

## Phase D: distribution (D26)

| id | task | deps | status |
|---|---|---|---|
| D.001 | fat jar (`:asyncapi-cli:shadowJar`, `asyncapi.fat-jar`) + jbang catalog (`jbang-catalog.json`); `autocomplete` → OQ30 | C.016, G.012 | done |
| D.002 | GraalVM native-image (linux-x64/arm64, macos-arm64, windows-x64) | D.001 | deferred (owner: JVM + Node first) |
| D.003 | npm package (`@asyncapi/cli-kmp`): `:asyncapi-cli:npmPackage` → `asyncapi-cli/build/npm` (bin `asyncapi`, Kotlin/JS ES modules, Node >= 18) | C.016, G.012 | done |
| D.004 | Docker image | D.002 | deferred (with D.002) |
| D.005 | release workflow per module + CLI artifacts (RELEASING.md TODO) | D.001..D.004 | out (written in the asyncapi org) |

## Excluded src

| upstream src | reason |
|---|---|
| `generators/template/Constants.ts` | scaffold, not ported (D6) |
| `generators/template/TemplateConstrainer.ts` | scaffold, not ported (D6) |
| `generators/template/TemplateDependencyManager.ts` | scaffold, not ported (D6) |
| `generators/template/TemplateFileGenerator.ts` | scaffold, not ported (D6) |
| `generators/template/TemplateGenerator.ts` | scaffold, not ported (D6) |
| `generators/template/TemplatePreset.ts` | scaffold, not ported (D6) |
| `generators/template/TemplateRenderer.ts` | scaffold, not ported (D6) |
| `generators/template/constrainer/ConstantConstrainer.ts` | scaffold, not ported (D6) |
| `generators/template/constrainer/EnumConstrainer.ts` | scaffold, not ported (D6) |
| `generators/template/constrainer/ModelNameConstrainer.ts` | scaffold, not ported (D6) |
| `generators/template/constrainer/PropertyKeyConstrainer.ts` | scaffold, not ported (D6) |
| `generators/template/presets/DescriptionPreset.ts` | scaffold, not ported (D6) |
| `generators/template/renderers/ClassRenderer.ts` | scaffold, not ported (D6) |
| `generators/template/renderers/EnumRenderer.ts` | scaffold, not ported (D6) |
| `generators/typescript/presets/JsonBinPackPreset.ts` | D8 async / Node-only |
| `helpers/XsdToMetaModel.ts` | D3 XSD |
| `models/XsdSchema.ts` | D3 XSD |
| `processors/TemplateInputProcessor.ts` | scaffold, not ported (D6) |
| `processors/TypeScriptInputProcessor.ts` | D3 TypeScript input |
| `processors/XsdInputProcessor.ts` | D3 XSD |

## Specs not mapped 1:1 to a src file

Assign to the task they exercise (or a dedicated task), or exclude with a reason.

| spec | assigned to |
|---|---|
| `test/generators/template/TemplateConstrainer.spec.ts` | excluded: D6 |
| `test/generators/template/TemplateGenerator.spec.ts` | excluded: D6 |
| `test/generators/template/TemplateRenderer.spec.ts` | excluded: D6 |
| `test/generators/typescript/preset/JsonBinPackPreset.spec.ts` | excluded: D8 |
| `test/processors/TemplateInputProcessor.spec.ts` | excluded: D6 |
| `test/processors/TypeScriptInputProcessor.spec.ts` | excluded: D3 TypeScript input |
| `test/processors/XsdInputProcessor.spec.ts` | excluded: D3 XSD |
| `test/runtime/runtime-cplusplus.spec.ts` | excluded: compiles/runs generated code with real toolchains; parity covered by oracle goldens (D10) |
| `test/runtime/runtime-csharp.spec.ts` | excluded: compiles/runs generated code with real toolchains; parity covered by oracle goldens (D10) |
| `test/runtime/runtime-go.spec.ts` | excluded: compiles/runs generated code with real toolchains; parity covered by oracle goldens (D10) |
| `test/runtime/runtime-java.spec.ts` | excluded: compiles/runs generated code with real toolchains; parity covered by oracle goldens (D10) |
| `test/runtime/runtime-kotlin.spec.ts` | excluded: compiles/runs generated code with real toolchains; parity covered by oracle goldens (D10) |
| `test/runtime/runtime-php.spec.ts` | excluded: compiles/runs generated code with real toolchains; parity covered by oracle goldens (D10) |
| `test/runtime/runtime-python.spec.ts` | excluded: compiles/runs generated code with real toolchains; parity covered by oracle goldens (D10) |
| `test/runtime/runtime-rust.spec.ts` | excluded: compiles/runs generated code with real toolchains; parity covered by oracle goldens (D10) |
| `test/runtime/runtime-scala.spec.ts` | excluded: compiles/runs generated code with real toolchains; parity covered by oracle goldens (D10) |
| `test/runtime/runtime-typescript/test/DefaultAddressTest.spec.ts` | excluded: compiles/runs generated code with real toolchains; parity covered by oracle goldens (D10) |
| `test/runtime/runtime-typescript/test/JsonBinPackPreset.spec.ts` | excluded: D8 |
| `test/runtime/runtime-typescript/test/Marshalling.spec.ts` | excluded: compiles/runs generated code with real toolchains; parity covered by oracle goldens (D10) |
| `test/runtime/runtime-typescript/test/NamedAddressTest.spec.ts` | excluded: compiles/runs generated code with real toolchains; parity covered by oracle goldens (D10) |
