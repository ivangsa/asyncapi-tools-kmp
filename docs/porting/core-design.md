# Core design under D20 (proposal)

Status: proposal, design only. Scope: phase-1 core (`metamodel`, `interpreter`, `input`, `split`, `constrain`, `render`, `util`, `jscompat`).
Basis: current Kotlin on `main` @ bebda30 (~4.7k main / ~5.7k test lines) and upstream `f8e205b`.
Rule kept throughout: generated text byte-identical (D10/D19); everything else is free (D20).

## 1. Input schema representation

**Recommendation: no schema classes.** Delete `Draft4/6/7Schema` (and do not port `AsyncapiV2Schema`, `OpenapiV3Schema`, `SwaggerV2Schema`). The interpreter reads map-contract values directly: a schema is `Map<String, Any?>` or `Boolean`.

Why the classes exist upstream, and what replaces them:
| upstream use | replacement |
|---|---|
| `X.toSchema(input)` deep copy (identity-preserving) before interpreting | processors that annotate (`x-modelgen-inferred-name`, re-linked `allOf`/`oneOf`) build an identity-preserving `MutableMap` copy (`copySchemaGraph`, `util`); never mutate the caller's map |
| `instanceof Draft4Schema` (const ignored), `instanceof Draft4/6Schema` (if/then/else ignored) | `SchemaDialect` of the run |
| `instanceof AsyncapiV2/SwaggerV2/OpenapiV3Schema` (discriminator, const→enum) | `SchemaDialect` of the run |
| typed TS fields | small internal read view (extension properties) |

All nodes of one run have the same class upstream (toSchema converts the whole tree), so a per-run dialect is exact. Plain objects (tests, direct callers) match no `instanceof`: that is `DRAFT7`.

```kotlin
internal enum class SchemaDialect(val hasConst: Boolean, val hasIfThenElse: Boolean, val discriminator: Discriminator) {
    DRAFT4(false, false, NONE), DRAFT6(true, false, NONE), DRAFT7(true, true, NONE),
    ASYNCAPI(true, true, STRING), SWAGGER2(true, true, STRING), OPENAPI3(true, true, PROPERTY_NAME),
}
internal typealias Schema = Map<String, Any?>            // a schema value is Schema | Boolean
internal val Schema.allOf: List<Any?>? get() = this["allOf"] as? List<Any?>
internal val Schema.properties: Map<String, Any?>? get() = this["properties"] as? Map<String, Any?>
internal fun Schema.string(key: String): String? = this[key] as? String
// ~30 one-liners; wrong JSON type (e.g. `properties: null`) reads as absent ⇒ Q4 disappears.
```
Notes: `reflectSchemaNames` upstream runs on the raw input before `toSchema`, so its `instanceof Draft4/6` never matches: it always walks draft-6/7 keywords. Keep that (comment, no quirk). `originalInput` everywhere = the map-contract node (or the processor's copy), exactly what presets read upstream.

## 2. CommonModel and interpreter

`CommonModel` becomes an internal typed class (graph node: no data class, identity only, rule 7):
```kotlin
internal class CommonModel {
    var id: String? = null                     // $id
    var type: TypeSpec? = null                 // keeps upstream string | string[] shape (observable: isNullable, any-type checks in CommonModelToMetaModel)
    var enum: MutableList<Any?>? = null
    var const: ConstValue? = null              // ConstValue(value: Any?): distinguishes absent from JSON null
    var discriminator: String? = null
    var items: Items? = null                   // sealed: Items.Single(model) | Items.Tuple(MutableList<CommonModel>)
    var properties: MutableMap<String, CommonModel>? = null
    var additionalProperties: CommonModel? = null
    var patternProperties: MutableMap<String, CommonModel>? = null
    var additionalItems: CommonModel? = null
    var required: MutableList<String>? = null
    var union: MutableList<CommonModel>? = null
    var extend: MutableList<CommonModel>? = null
    var format: String? = null
    var originalInput: Any? = null             // Schema | Boolean
    fun deepCopy(): CommonModel                // was toCommonModel(model); identity-preserving
    // addTypes/removeType/setType, addItem/addItemTuple/addItemUnion, addEnum/removeEnum,
    // addProperty/addAdditionalProperty/addPatternProperty/addAdditionalItems, addExtendedModel, isRequired
}
internal sealed interface TypeSpec { class One(val name: String); class Many(val names: MutableList<String>) }
```
- Mutable on purpose: the interpreter builds it incrementally and merges in place.
- Nullable collections keep JS "undefined vs empty" (`{}`/`[]` are truthy in JS, so upstream `!x` is `x == null` here).
- **Sharing is preserved, not fixed:** `mergeTo.properties = mergeFrom.properties`, `mergeTo.type = mergeFrom.type` then in-place `push` alias lists/maps between models upstream; this can change output, so merge keeps the same assignments. Values read from input are copied (input may be immutable; upstream never mutates input-aliased lists in place).
- Merge (`mergeCommonModels`, companion → top-level internal `merge(to, from, originalInput, options)`) keeps the algorithm and order; quirks stay fixed: Q4 (gone, view), Q9 (`TypeSpec.contains` = equality), Q12 (const copied verbatim; `deepCopy` never descends into `const`/`enum`/`originalInput`), Q13 (`const` merge = `to.const ?: from.const`, property re-apply when `from.const != null`). Enum/required dedup uses `jsonValueEquals` (numbers by value, `1L == 1.0`; containers by identity) because JS dedups `1`/`1.0` and that shows in enums.
- `MergingOptions(constrictModels: Boolean = true)`.

**Interpreter structure**
```kotlin
internal class Interpreter(private val dialect: SchemaDialect = SchemaDialect.DRAFT7) {
    private var anonymCounter = 1
    private val seen = IdentityMap<Schema, CommonModel>(); private var seenTrue: CommonModel? = null
    fun interpret(schema: Any?, ctx: InterpretContext = InterpretContext()): CommonModel?
    fun interpretAndCombine(schema: Any?, into: CommonModel, rootSchema: Any?, ctx: InterpretContext, merging: MergingOptions = MergingOptions())
    fun discriminatorProperty(schema: Any?): String?      // from dialect
}
internal data class InterpretContext(                       // per call; keywords derive copies (not: allowInheritance=false; properties: discriminator)
    val allowInheritance: Boolean = false, val ignoreAdditionalProperties: Boolean = false,
    val ignoreAdditionalItems: Boolean = false, val discriminator: String? = null, val disableCache: Boolean = false,
)
// interpreter/AllOf.kt etc.: internal fun Interpreter.interpretAllOf(schema: Schema, model: CommonModel, ctx: InterpretContext)
```
- Keyword functions = private/internal extension functions, one file per upstream keyword file, called in upstream order from `interpretSchemaObject`. No `InterpreterFunctions` table, no `open` methods.
- Truthiness sites become explicit, per-site, value-domain-aware Kotlin: e.g. `interpretName` = `title.nonEmpty() ?: id.nonEmpty() ?: inferredName.nonEmpty()`; `format` set only if non-empty. Where upstream truthiness is a bug that shows in output (e.g. `CommonModelToMetaModel.ts:29` `if (commonModel.const)` drops `0/false/""`), log a quirk (D19) instead.
- **Tests replace jest module mocks with behavior:** feed a schema map to a real `Interpreter`, assert the resulting `CommonModel` (or, from M1.018 on, the `MetaModel`). "Was keyword X called with options Y" becomes "the observable result of Y" (e.g. discriminator ⇒ property const becomes enum). No mocking seam in production code.

## 3. MetaModel / ConstrainedMetaModel

- `sealed class MetaModel(var name: String, val originalInput: Any?, val options: MetaModelOptions)` with final subclasses `AnyModel, FloatModel, IntegerModel, StringModel, BooleanModel, ReferenceModel, ObjectModel, ArrayModel, TupleModel, UnionModel, EnumModel, DictionaryModel`. Exhaustive `when` everywhere (constrain, split, type mapping).
- `sealed class ConstrainedMetaModel(...)` is a **separate hierarchy** (not a subclass of `MetaModel`): fields `name`, `originalInput`, `type: String`, `options: ConstrainedMetaModelOptions`. This removes the "TS narrows `const`/`discriminator`/`extend`" casts: each hierarchy has its own option types.
```kotlin
class MetaModelOptions(var const: ConstOption? = null, var discriminator: DiscriminatorOption? = null,
    var isNullable: Boolean = false, var format: String? = null, var extend: MutableList<MetaModel>? = null, var isExtended: Boolean = false)
class ConstrainedMetaModelOptions(var const: ConstrainedConst? = null /* originalInput + value */,
    var discriminator: ConstrainedDiscriminator? = null /* name + type */, var isNullable: Boolean = false, var format: String? = null,
    var extend: MutableList<ConstrainedMetaModel>? = null, var isExtended: Boolean = false,
    var parents: MutableList<ConstrainedMetaModel>? = null, var implementedBy: MutableList<ConstrainedMetaModel>? = null)
```
- `isNullable` default `false` (upstream readers only use truthiness or `=== true`; verified for all generators). Same for `isExtended`.
- Option classes are plain mutable classes (not data classes: they hold graph refs). `DictionaryModel.serializationType: DictionarySerialization { NORMAL, UNWRAP }`.
- `getNearestDependencies(visited: IdentitySet<ConstrainedMetaModel> = IdentitySet())` (Q5 fix becomes trivially natural; no `mergePartialAndDefault`). `containsPropertyType<T>()` inline reified.
- Presets read `originalInput` through a public helper `fun Any?.field(key: String): Any?` (null-safe map lookup), not casts.

## 4. Options and presets

- Delete `Partials.kt`/`DeepPartial`. Options = immutable `data class`es with defaults; nested defaults = nested data classes with defaults; override with named args / `copy`. Upstream array-concat in `mergePartialAndDefault` only hits `presets` (default empty), so concat semantics are irrelevant.
- Common generator options = interface implemented by each language's data class:
```kotlin
interface CommonGeneratorOptions<P : Any, DM : DependencyManager> {
    val indentation: Indentation              // data class Indentation(val type = SPACES, val size = 2)
    val defaultPreset: P
    val presets: List<P>
    val processorOptions: ProcessorOptions
    val dependencyManager: (() -> DM)?        // null = language default factory (built from these options); share one instance via { shared }
}
data class TypeScriptOptions(
    override val indentation: Indentation = Indentation(), override val presets: List<TypeScriptPreset> = emptyList(), ...,
    val modelType: TsModelType = TsModelType.CLASS, val enumType: TsEnumType = TsEnumType.ENUM, ...,
    val typeMapping: TypeMapping<TypeScriptOptions, TsDependencyManager> = TypeScriptDefaultTypeMapping,
    val constraints: Constraints<TypeScriptOptions> = TypeScriptDefaultConstraints,
) : CommonGeneratorOptions<TypeScriptPreset, TsDependencyManager>
```
  String unions (`'class' | 'interface'`) → enums. `Constraints`/`TypeMapping` become `data class`es of function values (partial override = `TypeScriptDefaultConstraints.copy(modelName = ...)`). Upstream's internal per-call `{ dependencyManager } as DeepPartial<Options>` becomes an explicit internal parameter of `render(...)`/`constrain(...)`.
- **Presets (D9, callbacks, sync D8):** per language a data class of optional hook groups, hooks = `fun interface`s returning `String`:
```kotlin
fun interface PresetHook<A> { fun render(args: A): String }
class ClassPresetArgs(val model: ConstrainedObjectModel, val inputModel: InputMetaModel, val renderer: TsClassRenderer, val content: String)
data class TsClassPreset(val self: PresetHook<ClassPresetArgs>? = null, val ctor: ..., val property: PresetHook<ClassPropertyArgs>? = null, ...)
data class TypeScriptPreset(val `class`: TsClassPreset? = null, val `interface`: ..., val enum: ..., val type: ...)
```
  Chaining identical to `AbstractRenderer.runPreset`: default preset first, then `presets` in order, each gets the previous `content`.
  **Preset options:** `PresetWithOptions`/`isPresetWithOptions` (`utils/guards.ts`) are dropped; presets with options are factory functions capturing typed options (`typeScriptCommonPreset(TsCommonPresetOptions(marshalling = true))`). Hooks of the default preset read generator options via `renderer.options`. (Amends D9's "same args"; the JS facade maps `{preset, options}` to the factory.)
- **Processor options (closes OQ14):** composition, flattened for the user:
```kotlin
data class ProcessorOptions(val jsonSchema: JsonSchemaOptions = JsonSchemaOptions(), val openapi: OpenApiOptions = OpenApiOptions())
data class JsonSchemaOptions(val allowInheritance: Boolean = false, val ignoreAdditionalProperties: Boolean = false,
    val ignoreAdditionalItems: Boolean = false, val interpretSingleEnumAsConst: Boolean = false,
    val propertyNameForAdditionalProperties: String = "additionalProperties")
```
  Deprecated `interpreter` field dropped (no compat, D20). `discriminator`/`disableCache` are internal (`InterpretContext`). `jsonSchema` applies to every processor (upstream: AsyncAPI/OpenAPI also call `convertSchemaToMetaModel`).
- **Sync vs suspend (D8):** `InputProcessor.process(input, options): InputMetaModel` is sync. JSON Schema path: `reflectSchemaNames` → (deref) → interpret. Sync `process` on JSON Schema containing a `$ref` string throws `UnresolvedRefException` with a pointer to the async entry. Async entry: `suspend fun JsonSchemaInputProcessor.processResolvingRefs(input, options): InputMetaModel` (reflect → `SchemaDereferencer` → same sync tail). Generators accept `Any?` or `InputMetaModel`, so the user chains `generate(processResolvingRefs(...))`; convenience `suspend fun AbstractGenerator.generateResolvingRefs(input)`. Java blocking / JS Promise wrappers in phase 6.

## 5. Logger, FormatHelpers, constraints, Splitter, DependencyManager

- **Logger (D18 relaxed):** keep global `Logger` with `Logger.setLogger(ModelLogger?)`; same levels and message texts. `interface ModelLogger { fun debug(message: String, vararg context: Any?) {} ... }` (defaults no-op; `message: String`, not `Any?`). Call sites build messages with Kotlin templates; Q10 stays fixed.
- **FormatHelpers:** keep as public `object` (presets/users call it); internals keep `jsSplit`/`jsCodePoints` (they shape generated names). Q2/Q3 stay fixed. `IndentationTypes` enum kept.
- **Constraints/constrainers:** keep algorithms (`constrainMetaModel`, `applyTypesAndConst`, cyclic handling). Public constraint helpers get Kotlin names (`NO_NUMBER_START_CHAR` → `noNumberStartChar`, `NO_DUPLICATE_PROPERTIES` → `noDuplicateProperties`, ...); contexts stay classes. `ApplyingTypesOptions.safeTypes: List<KClass<*>>` → `(ConstrainedMetaModel) -> Boolean`. Log-message `templateString` keeps `jsToString` (message text only, cheap).
- **Splitter:** keep; `SplitOptions` → data class with `Boolean = false` fields.
- **DependencyManager:** keep `open class AbstractDependencyManager(val dependencies: MutableList<String> = mutableListOf())`; `renderJavaScriptDependency`, `makeUnique` (identity) unchanged.
- `OutputModel`, `RenderOutput`, `InputMetaModel`: plain classes; drop `ToOutputModelArg`/`toOutputModel` (constructor). `InputMetaModel.models: MutableMap<String, MetaModel>` insertion-ordered (model order is part of the golden).

## 6. jscompat

| keep (shows in generated text) | delete |
|---|---|
| `ChangeCase` (all), `jsonStringify`, `jsNumberToString` | `JsOperators.kt`: `jsTruthy`, `jsOr`, `jsStrictEquals`, `jsIncludes`, `jsUnique` |
| `jsSplit`, `jsCodePoints` (FormatHelpers naming) | `JsPropsObject.kt` (`props`, `jsProp`, `jsGet`, `jsHas`, `objectEntries`, `isJsObject`, `internalToSchema`) |
| `jsToString` (`${value}` of enum/const values in constrainers) | `util/Partials.kt` |
| `jsonValueEquals` (renamed `jsSameValueZero`; enum/const dedup and comparison) | `interpreter.spreadObject` (→ `toMap()`), `jsArraySet` |

Rule for agents unchanged (CLAUDE.md rule 6): a new helper needs a spec/golden on generated output.

## 7. Public API surface

```kotlin
val gen = TypeScriptGenerator(TypeScriptOptions(modelType = TsModelType.INTERFACE, presets = listOf(typeScriptDescriptionPreset())))
val models: List<OutputModel> = gen.generate(resolvedMap)                         // AsyncAPI/OpenAPI/Swagger/JSON Schema w/o $ref
val files = gen.generateCompleteModels(resolvedMap, TsCompleteModelOptions(exportType = TsExportType.NAMED))
val input = JsonSchemaInputProcessor().processResolvingRefs(rawSchema)             // suspend, D5/D8
val more = gen.generate(input)
Logger.setLogger(myLogger)
```
- **Public:** generators, their options/enums/preset types/hook args/renderers (presets receive them), built-in preset factories, `OutputModel`, `RenderOutput`, `InputMetaModel`, `MetaModel`/`ConstrainedMetaModel` hierarchies + options, `Constraints`/`TypeMapping` + contexts + constraint helpers, `FormatHelpers`, `IndentationTypes`, `ProcessorOptions`/`JsonSchemaOptions`/processors, `Logger`/`ModelLogger`, `AbstractDependencyManager` + language managers.
- **Internal:** `CommonModel`, interpreter, `SchemaDialect`, schema view, `CommonModelToMetaModel`, splitter, `constrainMetaModel`/`applyTypesAndConst`, `jscompat`, `IdentityMap/Set`, `copySchemaGraph`.
- Turn on `explicitApi()` for `asyncapi-modelina` in the last migration step; tests use `internal` freely (same module).

## 8. Test strategy

| file(s) | fate |
|---|---|
| `jscompat/*Test`, `util/FormatHelpersTest`, `util/IdentityTest`, `constrain/ConstraintsTest`, `constrain/TypeHelpersTest`, `render/DependencyHelpersTest`, `metamodel/RenderOutputTest`, `testing/SnapshotsTest` | survive (renames only) |
| `constrain/ConstrainHelpersTest`, `metamodel/ConstrainedMetaModelTest`, `split/SplitterTest`, `metamodel/OutputModelTest`, `util/LoggingInterfaceTest`, `interpreter/UtilsTest`, `testing/TestConstrainer` | adapt to new constructors/options; same assertions |
| `metamodel/CommonModelTest` (100 tests) | rewrite against typed API; keep merge/add*/type behaviors; drop prop-bag/`toCommonModel`-of-plain-map tests |
| `interpreter/Interpret*Test` (16 files, ~90 tests), `InterpreterTest` | rewrite as behavior tests (schema in → model out); drop pure call-recording tests (dispatch order, "interpret called with options X") where no observable result exists; list dropped per commit |
| `interpreter/IntepreterTest` (CommonModel snapshot) | drop (internal-structure snapshot, D20); replaced by explicit asserts |
| `metamodel/Draft4/6/7SchemaTest`, `util/PartialsTest` | drop (code deleted); Q4 → view test "non-object `properties` ignored" |
| `interpreter/InterpreterMocks.kt`, `metamodel/CommonModelJs.kt` (`JsView`) | delete |
| `testing/JestMatchers.kt` | keep `MockFn`/`MockLogger` (Logger and TestConstrainer specs still record calls); delete `jestEquals`/`JsPrettyObject` glue once unused |
| `testing/PrettyFormat.kt` | keep, reduced to strings/plain values (`.snap` entries of generated code are pretty-formatted strings) |

Safety net during the refactor: step R3 below writes the behavior tests against the **current** implementation first, so the rewrite is verified by tests that already pass. From M1.018 on, `CommonModelToMetaModel` and JSON Schema processor specs plus oracle JSON-Schema cases (golden = TS output, usable from M2.001) are the real parity check.

## 9. Migration plan

Manifest: add section "Phase 1b: D20 core refactor" (R.001–R.008); M1.004 → `dropped (D20)`; M1.011–M1.013 → `dropped (D20)`.

| step | commit | content | size (±lines) |
|---|---|---|---|
| R.001 | `refactor(R.001): drop Partials` | `getNearestDependencies(visited)`, delete `Partials.kt` + test | −200 |
| R.002 | `refactor(R.002): sealed MetaModel hierarchies` | sealed `MetaModel`/`ConstrainedMetaModel`, split option types, `isNullable=false`, enums; adapt constrain/split/render + tests | ~800 touched |
| R.003 | `test(R.003): behavioral interpreter specs` | new behavior tests on current code via a tiny test accessor; delete mock-based duplicates | +900 / −1100 |
| R.004 | `refactor(R.004): typed CommonModel` | typed fields, `TypeSpec`, `Items`, `ConstValue`, merge; interpreter adapted mechanically; rewrite `CommonModelTest` | ~1800 touched |
| R.005 | `refactor(R.005): interpreter on map-contract schemas` | schema view, `SchemaDialect`, `InterpretContext`, extension keyword fns; delete `Draft*Schema`, `JsPropsObject`, `InterpreterFunctions` | −700 net |
| R.006 | `refactor(R.006): trim jscompat` | delete `JsOperators`, rename `jsonValueEquals`; remove test JS glue | −250 |
| R.007 | `refactor(R.007): options, logger, naming` | `ProcessorOptions`/`JsonSchemaOptions` (closes OQ14), `ModelLogger`, constraint helper names, `SplitOptions` | ~400 touched |
| R.008 | `build(R.008): explicitApi + docs` | visibility pass; CLAUDE.md test helpers, quirks Q4/Q11 rows (obsolete), GLOSSARY unchanged | small |

Net: main ~4.7k → ~3.7k, tests ~5.7k → ~4.5k. Roughly 3–4 agent-days; each step green on JVM+JS.

Impact on remaining tasks:
- **M1.018** (`CommonModelToMetaModel` + `JsonSchemaInputProcessor`): written directly on typed `CommonModel` and sealed `MetaModel`; processor = dialect from `$schema`, `reflectSchemaNames` on a copy, sync/suspend split as in §4; log `if (commonModel.const)` falsy drop as a new quirk. Split into M1.018a (converter) and M1.018b (processor) if large.
- **M1.019** `InputProcessor`: ordered list of processors (`asyncapi`, `swagger`, `openapi`, `avro` opt-in, JSON Schema default); constructor-injectable list replaces `setProcessor`.
- **M1.020** `AbstractGenerator`/`AbstractRenderer`/`Preset`: per §4; `utils/guards.ts` dropped. Generation stays sync.
- **M1.028** `PresetHelpers.hasPreset`: unused in upstream `src`; with typed lists it is `presets.any { it === p }` → `dropped (D20)`.
- **Phase 2 (TypeScript)** and later generators: options/presets per §4 from the start; specs build data classes instead of partial objects; snapshot of generated code unchanged. Phase 3 processors produce copies + `SchemaDialect` instead of schema classes (no `AsyncapiV2Schema`/`OpenapiV3Schema`/`SwaggerV2Schema` tasks).

## Owner decisions (D21)
1. Custom output-language generators: **not supported**; `AbstractGenerator`, constrain and split APIs are internal (can open later).
2. Presets with options: **factory functions** (amends D9); no `PresetWithOptions`, no `options` hook arg.
3. Logger: **in generator/processor options**, no-op default; no global mutable `Logger` (amends D18).
4. Timing: **R.001–R.008 before M1.018**.

## Deviations during implementation
- R.001 `getNearestDependencies`: `IdentitySet` is internal, so it cannot be a public parameter. Public API = no-arg `getNearestDependencies()` (fresh visited set per call, Q5); recursion is private (R.002: one exhaustive `when`, no overrides).
- R.002 `ConstrainedMetaModel` constructor keeps upstream copy semantics: stores a copy of the options with fresh `ConstrainedConst`/`ConstrainedDiscriminator` (lists shared), so models never share option objects (cyclic `AnyModel` replacement, future generator constrainers). `safeTypes` stays `List<KClass<*>>` until R.007.
- R.003 test accessor = `interpreter/InterpreterTestAccess.kt` (`interpretSchema(schema, allowInheritance=…, …)`, `combineSchema`, read-only model views `typeValue`, `property(name)`, `itemModel`, `tupleModels`, `constValue`/`hasConst`, …). Interpreter specs use only these; R.004/R.005 adapt this file, not the specs. Production seam `InterpreterFunctions`/`open` interpreter is now unused by tests; R.005 deletes it as planned. `items: [false, {...}]` crashes the port (upstream: sparse array): OQ15, decide in R.004.
- R.004 `mergeCommonModels` stays a top-level internal fun (upstream name, not `merge`); params `(mergeTo, mergeFrom, originalInput, options, alreadyIteratedModels)`. `MergingOptions` internal. `const` merge = `to.const ?: from.const` on `ConstValue`, so a JSON `null` const now survives (was JS `??`; Q13 row updated, no observable output: CommonModelToMetaModel drops falsy consts). `required`/`type` read from input are copied (`filterIsInstance<String>`; wrong JSON types read as absent). Tuple gaps (`items: [false, {...}]`) filled with an all-types model: Q14, closes OQ15. `addItem` on tuple items = `error()` (unreachable; upstream merges the array as a model). `removeEnum(Any?)` with a list value recurses like upstream.
- R.005 `ProcessorOptions` deprecated `interpreter` field dropped now (it exposed `InterpreterOptions`, replaced by internal `InterpretContext`); class left empty until R.007. `SchemaDialect` gets a 4th flag `constAsEnum` (AsyncAPI/Swagger/OpenAPI: discriminator ⇒ `const` also becomes enum) and `discriminatorProperty` is implemented per dialect now (was TODO M3); upstream dialect specs still ported with M3.001–M3.003, `SchemaDialectTest` covers the mapping. Schema view: wrong JSON type = absent everywhere (also `items`, `additionalProperties`, `not`, `title`/`$id` names: non-string names ignored). Non-object/non-Boolean schema values give an empty model and are not cached (upstream caches primitives by value). Keyword fns are `Interpreter` extensions taking `Schema` (Boolean schemas never reach them); `interpretAndCombineSchema` → `interpretAndCombine`.
- R.006 `jsonValueEquals` lives in `jscompat/JsJson.kt`; one predicate for add/remove/merge dedup (NaN = NaN also on removal; JSON has no NaN, so unobservable). Test glue removed: `jestEquals`/`assertJestEquals`/`assertJestMatchObject`, `JsPrettyObject`/`JsUndefined`; `MockFn.assertCalledWith` uses plain `equals` (plain args only); `assertNthCalledWith` dropped (unused). `SplitterTest` keeps its private structural `toEqual` for MetaModel graphs.
- R.007 Logger (D21, replaces §5 global `Logger`): `util/ModelLogger` interface, all levels default no-op, `ModelLogger.NONE`; `ProcessorOptions.logger` (generator options get one in M1.020). Threaded explicitly: `Interpreter(dialect, logger)`, `CommonModel.add*`/`mergeCommonModels(…, logger)` and `constrainMetaModel(…, safeTypes, logger)` take it as a trailing param defaulting to `NONE` (tests omit it); `ApplyingTypesOptions.logger`. `ProcessorOptions(jsonSchema, openapi, logger)` with `OpenApiOptions(includeComponentSchemas)` (upstream `OpenAPIInputProcessorOptions`), all in `metamodel/ProcessorOptions.kt`. `JsonSchemaOptions.toInterpretContext()` (internal, interpreter pkg). Dialect from `$schema` = `SchemaDialect.ofJsonSchema(input)` (draft-04/06 URIs, else DRAFT7). `safeTypes` default `{ true }` (upstream default list = every type). `OutputModel` final, constructor only. `SplitOptions` data class. Specs: `LoggingInterfaceTest` → `ModelLoggerTest` (dropped: 4× `should overwrite existing logger`, global setter gone; level tests collapsed); `OutputModelTest` dropped `should return an array of OutputModel`; merge-spy tests inject `MockLogger`.
- R.008 `explicitApi()` on. Internal beyond §7: `ConstrainContext` (only `constrainMetaModel` takes it), `getTypeFromMapping`, `SplitOptions`/`split`, `renderJavaScriptDependency`/`makeUnique` (DependencyHelpers), FilterHelpers (`getNormalProperties`, `getDictionary`, `getOriginalPropertyList`): renderer/generator internals; open when a preset needs them. Public: MetaModel/ConstrainedMetaModel hierarchies + options, `Constraints` + `*Context`/`*Constraint`, constraint helpers, `TypeMapping`/`TypeContext`, `InputMetaModel` (now final), `OutputModel`, `RenderOutput`, `ProcessorOptions`/`JsonSchemaOptions`/`OpenApiOptions`, `AbstractInputProcessor`, `AbstractDependencyManager`, `ModelLogger`, `FormatHelpers`. GLOSSARY unchanged.
- M1.018 `CommonModelToMetaModel` → `input/CommonModelToMetaModel.kt`: internal class per run (cache = `IdentityMap`), `convertToMetaModel(model, JsonSchemaOptions, logger)`; converter order and cache writes (union/object only if absent, array/tuple overwrite) kept. Q9 via `TypeSpec.contains`. Q15 (falsy const) fixed; oracle patches Q1/Q12/Q13/Q15 added (Q12/Q13 were fixed in R.004 without patch; Q13 becomes observable with Q15). `JsonSchemaInputProcessor`: sync `process` = `$schema` check → reflect names (on copies) → `handleRootReference` → `requireNoRefs` (`UnresolvedRefException`, public) → interpret with `SchemaDialect.ofJsonSchema`; `suspend processResolvingRefs(input, options, baseUri = "memory://anonymous")` derefs with json-schema-ref-parser-kmp (`input/JsonSchemaRefs.kt`): named schema → JSON text (no map API) → `RefParser.fromText`; upstream `excludedPathMatcher` (examples) via placeholders; JSRP leaves circular refs as `$ref` maps, re-linked to the same instance (OQ16). `shouldProcess` is false for non-object/non-Boolean input (upstream: true for primitives, then fails). `reflectSchemaNames`, `handleRootReference`, `convertSchemaToCommonModel`/`convertSchemaToMetaModel(schema, options, dialect)` internal in the companion. Errors: `IllegalArgumentException` with upstream messages.
- M1.019 `InputProcessor(processors = defaultProcessors(), defaultProcessor = JsonSchemaInputProcessor())`: first processor whose `shouldProcess` accepts wins, else default (never asked). `defaultProcessors()` empty until phase-3 processors land (append there, upstream order asyncapi, swagger, openapi, avro). `suspend processResolvingRefs(input, options)` routes JSON Schema to the deref entry (for `generateResolvingRefs`, M1.020). No global `InputProcessor.processor` singleton.
- M1.020 `generators/AbstractGenerator.kt`: public abstract class, `internal constructor` + internal abstract language hooks (`render`, `renderCompleteModel`, `constrainToMetaModel(model, dm)`, `splitMetaModel`, `defaultDependencyManager`) = not extensible outside the module (D21; an internal superclass cannot be exposed by public generators). Public: `generate`/`generateCompleteModels(input, completeOptions)` (sync, skip processing for `InputMetaModel`, which is split in place like upstream), `process`, suspend `processResolvingRefs`/`generateResolvingRefs`/`generateCompleteModelsResolvingRefs`. Owns an `InputProcessor` (constructor param). `CommonGeneratorOptions<P, DM>` interface (`indentation: Indentation`, `defaultPreset`, `presets`, `processorOptions`, `dependencyManager: (() -> DM)?`, `logger`); generator logger is used as processor logger unless `processorOptions.logger` is set. `getPresets(type)` -> `presetsFor { it.group }` (default first, groups only). Error on missing extended model: `IllegalStateException`, upstream text. `render/Preset.kt`: `PresetHook<A>` fun interface, `PresetArgs<R, M>` (+ `PropertyPresetArgs`, `EnumItemPresetArgs`; no `options` arg), hook-group interfaces `CommonPreset`/`ClassPreset`/`InterfacePreset`/`EnumPreset` that language data classes implement; unused `PropertyType` dropped. `render/AbstractRenderer.kt`: self-typed `AbstractRenderer<O, R, P, M>`, `runPreset(hook selector, args factory)` protected (`renderer` = `this` typed as `R`); unused `generator` field dropped. `RenderOutput.toRenderOutput`/`ToRenderOutputArg` dropped. FilterHelpers/`renderJavaScriptDependency` stay internal: only built-in presets (TS marshalling, same module) use them.
- M2.001 TypeScript: `TypeScriptGenerator(options, inputProcessor)` + `generateCompleteModels(input)` overload (default exports). `TypeScriptOptions` data class; enums `TsModelType`/`TsEnumType`/`TsMapType`/`TsModuleSystem`/`TsExportType`; unused upstream `renderTypes` dropped. `TypeScriptPreset(classPreset, interfacePreset, enumPreset, typePreset)` (`class`/`interface` are keywords) of `TsClassPreset`/`TsInterfacePreset`/`TsEnumPreset`/`TsTypePreset`; `TypeScriptDefaultPreset` public, its groups internal. Renderers public with internal constructors (`TsClassRenderer`, ...; base `TypeScriptRenderer`/`TypeScriptObjectRenderer`). Constraint customization: `TsModelNameConstraints`/`TsPropertyKeyConstraints`/`TsEnumKeyConstraints` data classes of step functions + `typeScript*Constraint(...)` factories (upstream `default*Constraints(partial)`); `TypeScriptDefaultTypeMapping`/`TypeScriptDefaultConstraints`. Dictionary-key warning via `options.logger`. JS `Constants.ts` pulled forward (internal, M5.010). Truthy `const.value` checks = `constValueOf` (null/false/""/0 = none). Oracle: `run.mjs` case field `completeModels` (from main) (→ `generateCompleteModels`); shared inputs in `testing/oracle/inputs/`.
- M3.002/M3.003/M3.008/M3.009 OpenAPI/Swagger: no schema classes (D21), dialects `OPENAPI3`/`SWAGGER2`. `OpenApiInputProcessor`/`SwaggerInputProcessor` (Kotlin naming, like `OpenApiOptions`), registered in `defaultProcessors()` (swagger, openapi). `$ref` like JSON Schema (D5/D8): sync `process` = dereferenced document (`requireNoRefs`, `UnresolvedRefException`); `AbstractInputProcessor.processResolvingRefs(input, options, baseUri)` is now an open suspend member (default = `process`; `DEFAULT_BASE_URI` moved there), overridden by JSON Schema/OpenAPI/Swagger, so `InputProcessor.processResolvingRefs` just delegates. Whole document dereferenced first (upstream `SwaggerParser.dereference`, no examples exclusion: `dereferenceDocument(…, excludeExamples = false)`), then each schema named (`reflectSchemaNames(schema, name)`) and interpreted. `tryGetVersionOfDocument` internal. Map iteration in JS `Object.entries` order (`jscompat.jsObjectEntries`: integer-like response codes first). Swagger `delete` operations walked (Q40).
- M3.001/M3.004 `AsyncapiV2Schema` not ported (D21): `SchemaDialect.ASYNCAPI`. `input/AsyncApiInputProcessor` (public, sync): input = 3.x map contract only (no text/`file://`/parser-js document, D1; 2.x rejected by `shouldProcess`, D3); walk = parser-js v3 API of the raw-input path (OQ7 closed); light `requireContract` (channel/operation `x-parser-unique-object-id`, resolved operation channel). `convertToInternalSchema` = map copies cached by model name, id-less ones by identity (Q31), inner multi-format schema (Q30), tuple items share the cache (Q32); internal. Avro opt-in = `ProcessorOptions.avro` (D22): payloads whose multi-format `schemaFormat` is Avro are skipped unless set. Boolean `true` payload interpreted (upstream TypeError). Test-only dependency on `:asyncapi-parser` (`testing/AsyncApiInputs.kt`); golden runner sets `avro` for AsyncAPI cases (upstream default).
- M4.001–M4.005 C#: same shape as M2.001. `CSharpGenerator(options, inputProcessor)` + `generateCompleteModels(input)` overload (namespace `Asyncapi.Models`; reserved-keyword namespace = `IllegalArgumentException`). `CSharpOptions` data class; enums `CSharpCollectionType`/`CSharpModelType`; generator option `enforceRequired` dropped (never read upstream; only the Newtonsoft preset's own options are) → `CSharpNewtonsoftSerializerPresetOptions`. `CSharpPreset(classPreset, recordPreset, enumPreset)` of `CSharpClassPreset` (+`accessor`)/`CSharpRecordPreset` (+`getter`/`setter`)/`CSharpEnumPreset`; `CSharpDefaultPreset` public, groups internal. Renderers `CSharpClassRenderer`/`CSharpRecordRenderer`/`CSharpEnumRenderer` (base `CSharpRenderer`), internal constructors. Constraints: `CSharpModelNameConstraints`/`CSharpPropertyKeyConstraints` (+`noEnclosingNames`)/`CSharpEnumKeyConstraints` + `csharp*Constraint(...)` factories; `CSharpDefaultTypeMapping`/`CSharpDefaultConstraints`. Preset factories `csharpCommonPreset(CSharpCommonPresetOptions)`, `csharpJsonSerializerPreset()`, `csharpNewtonsoftSerializerPreset(options)`. Unrenderable models: warning via `options.logger`, empty output. `CSharpFileGenerator` → M6.004. Q60/Q61.
- M4.006–M4.012 Java: same shape as M2.001/M4.002. `JavaGenerator(options, inputProcessor)` + `generateCompleteModels(input)` overload; `JavaCompleteModelOptions(packageName = "Asyncapi.Models")` (reserved-keyword package = `IllegalArgumentException`). `JavaOptions` data class; enums `JavaCollectionType`/`JavaModelType`. `JavaPreset(classPreset, recordPreset, enumPreset, unionPreset)` of `JavaClassPreset`/`JavaRecordPreset` (+`ctor`)/`JavaEnumPreset` (+`ctor`/`getValue`/`fromValue`)/`JavaUnionPreset` (+`discriminatorGetter`); `JavaDefaultPreset` public, groups internal. Renderers `JavaClassRenderer`/`JavaRecordRenderer`/`JavaEnumRenderer`/`JavaUnionRenderer` (base `JavaRenderer`), internal constructors. `JavaDependencyManager` public. Constraints: `JavaModelNameConstraints`/`JavaPropertyKeyConstraints`/`JavaEnumKeyConstraints` + `java*Constraint(...)` factories; `JavaDefaultTypeMapping`/`JavaDefaultConstraints`. Enum without values → `Object` (upstream type `undefined`). `isEnum` private (no C# dependency). Unrenderable models: warning via `options.logger`, empty output. `JavaFileGenerator` → M6. Q71. Specs on 3.x `{schema}` payloads strip the payload's additionalProperties before comparing (Q30 fixed); 2.x spec documents converted to 3.0.0 (`testing/oracle/cases/java/spec-*`). Presets `javaCommonPreset(JavaCommonPresetOptions)`, `javaConstraintsPreset(JavaConstraintsPresetOptions)`, `javaDescriptionPreset()`, `javaJacksonPreset()`; Q70, Q72, Q73.
- M4.014 Kotlin: `KotlinGenerator(options, inputProcessor)` + `generateCompleteModels(input)` overload; `KotlinCompleteModelOptions(packageName = "Asyncapi.Models")` (upstream required field with `??` default). `KotlinOptions` (indentation 4 spaces), `collectionType: KotlinCollectionType { LIST, ARRAY }`. `KotlinPreset(classPreset, enumPreset)`; `KotlinClassPreset` = `self`/`additionalContent`/`property` only (renderer has no ctor/getter/setter); `KotlinEnumPreset.fromValue` typed (upstream renderer runs an untyped `fromValue` hook). `renderAnnotation(name, value, target: KotlinAnnotationTarget?)` (prefix union -> enum); map = named args (present keys only), other values positional (upstream: arrays as index-named args). Constraint customization like TS: `KotlinModelNameConstraints`/`KotlinPropertyKeyConstraints`/`KotlinEnumKeyConstraints` + `kotlin*Constraint(...)` factories (`noReservedKeywords: (String) -> String`, no options). Enum type of an enum without values = `Any` (upstream `undefined`). Non-object/enum root models: warning via `options.logger`, empty output.
- M5.007 Go: `GoGenerator(options, inputProcessor)` + `generateCompleteModels(input)` overload; `GoCompleteModelOptions(packageName = "AsyncapiModels")`. `GoOptions` (indentation 2 spaces, `unionAnyModelName`/`unionDictModelName`/`unionArrModelName`). `GoPreset(struct, enum, union)` of `GoStructPreset` (`field`, `discriminator`), `GoEnumPreset` (`item` with `index`), `GoUnionPreset` (`field`, `discriminator`); hook args `GoStructFieldPresetArgs.field`/`GoUnionFieldPresetArgs.field`/`GoEnumItemPresetArgs.index` (upstream names). Renderers `GoStructRenderer`/`GoEnumRenderer`/`GoUnionRenderer` (base `GoRenderer`). Constraint customization like Kotlin: `Go*Constraints` + `go*Constraint(...)`; `GoEnumKeyConstraints.noDuplicateKeys` keeps the 7-arg upstream shape (`GoNoDuplicateEnumKeys`). Enum value constraint returns JSON text for non-string/number values (boolean `"true"`, `null` -> `"null"`; upstream `undefined` n/a). Non-struct/enum/union root models: warning via `options.logger`, empty output. Q90.
- M5.019 Python: same shape as M4.014. `PythonGenerator(options, inputProcessor)` + `generateCompleteModels(input)` overload; `PythonCompleteModelOptions(packageName = "asyncapimodels")`. `PythonOptions` (indentation 2 spaces); deprecated, never read `importsStyle` dropped. `PythonPreset(classPreset, enumPreset)` of `PythonClassPreset` (`self`/`additionalContent`/`ctor`/`property`/`getter`/`setter`)/`PythonEnumPreset`; `PythonDefaultPreset` public, groups internal. Renderers `PythonClassRenderer` (`renderPropertyType(modelType, propertyType)` positional)/`PythonEnumRenderer` (base `PythonRenderer`), internal constructors. `renderClass`/`renderEnum` folded into `render`. Constraints: `PythonModelNameConstraints`/`PythonPropertyKeyConstraints`/`PythonEnumKeyConstraints` + `python*Constraint(...)` factories; `PythonDefaultTypeMapping`/`PythonDefaultConstraints`. Preset factories `pythonPydanticPreset()`, `pythonDataClassPreset()`, `pythonAttrsPreset()` , `pythonJsonSerializerPreset()` (M5.020); the union type mapping detects Pydantic by identity (`pythonPydanticPreset()` returns one shared instance, upstream `presets.includes(PYTHON_PYDANTIC_PRESET)`). `PYTHON_PRESETS` map dropped. Unrenderable models: warning via `options.logger`, empty output. `PythonFileGenerator` → phase 6. Q100–Q102.
- M5.021–M5.023 Rust: same shape as M4.014. `RustGenerator(options, inputProcessor)` + `generateCompleteModels(input)` overload; `RustOptions` (indentation 4 spaces); `RustCompleteModelOptions(supportFiles, packageOptions: RustPackageOptions)` (upstream `package`, a Kotlin keyword), `RustPackageFeatures { JSON }`. `RustPreset(structPreset, enumPreset, tuplePreset, unionPreset, packagePreset)`; hook args `RustStructFieldPresetArgs`/`RustTupleFieldPresetArgs` (upstream `fieldIndex` never passed: dropped, `field.index`)/`RustEnumItemPresetArgs`/`RustUnionItemPresetArgs`/`RustPackagePresetArgs`; renderers `RustStructRenderer`/`RustEnumRenderer`/`RustTupleRenderer`/`RustUnionRenderer`/`RustPackageRenderer` (base `RustRenderer`, `renderMacro`). `derive*` internal, one `when` per trait; enum values are JSON values and always derive (upstream `instanceof` never matches them). `generateCompleteSupport(input, completeOptions)` = in-memory `Cargo.toml`/`src/lib.rs` (`OutputModel` model = `ConstrainedAnyModel` placeholder named after the path, type `supportFile`: `ConstrainedMetaModel` is sealed); `AbstractGenerator.processInput` now internal for it; writing them = M6.012. Constraints: `RustModelNameConstraints`/`RustPropertyKeyConstraints`/`RustEnumKeyConstraints` + `rust*Constraint(...)`. Preset factory `rustCommonPreset(RustCommonPresetOptions(implementDefault, implementNew))` (`deriveDefault` never read: dropped). Union without discriminator and unrenderable models: warnings via `options.logger`. Q110–Q113.
- M5.025 Scala: same shape as M4.014 Kotlin. `ScalaGenerator(options, inputProcessor)` + `generateCompleteModels(input)` overload; `ScalaCompleteModelOptions(packageName = "Asyncapi.Models")`. `ScalaOptions` (indentation 2 spaces), `collectionType: ScalaCollectionType { LIST, ARRAY }`. `ScalaPreset(classPreset, enumPreset)` of `ScalaClassPreset` (`property`), `ScalaEnumPreset` (`item`, typed `fromValue`). Renderers `ScalaClassRenderer`/`ScalaEnumRenderer` (base `ScalaRenderer`); `renderAnnotation(name, value)`: map = named args, list = index-named args (upstream `Object.entries`), scalar positional. Constraint customization: `Scala*Constraints` + `scala*Constraint(...)`; `ScalaDefaultTypeMapping`/`ScalaDefaultConstraints`. Enum type of an enum without values = `Any` (upstream `undefined`). Non-object/enum root models: warning via `options.logger`, empty output. `ScalaFileGenerator` → M6.013.
- M5.004 Dart: same shape as M5.019. `DartGenerator(options, inputProcessor)` + `generateCompleteModels(input)` overload; `DartCompleteModelOptions(packageName = "AsyncapiModels")` (reserved-keyword package = `IllegalArgumentException`). `DartOptions` (indentation 2 spaces); `collectionType?: 'List'` dropped (single value = the default; the `T[]` branch is unreachable). `DartPreset(classPreset, enumPreset)` of `DartClassPreset` (`self`/`additionalContent`/`ctor`/`property`; no getter/setter hooks run upstream)/`DartEnumPreset`; `DartDefaultPreset` public, groups internal. Renderers `DartClassRenderer` (always-empty `renderAccessors` dropped)/`DartEnumRenderer` (base `DartRenderer`), internal constructors. `renderAnnotation(name, value)`: map = named args (empty name = value only), other values positional. `renderClass`/`renderEnum` folded into `render`. Constraints: `DartModelNameConstraints`/`DartPropertyKeyConstraints`/`DartEnumKeyConstraints` + `dart*Constraint(...)` factories; `DartDefaultTypeMapping`/`DartDefaultConstraints`. Preset factory `dartJsonSerializablePreset()` (M5.005, upstream `DART_JSON_PRESET`). Unrenderable models: warning via `options.logger`, empty output. `DartFileGenerator` → phase 6.
- M5.011–M5.013 JavaScript: same shape as M2.001 TypeScript. `JavaScriptGenerator(options, inputProcessor)` + `generateCompleteModels(input)` overload; `JavaScriptCompleteModelOptions` (empty, upstream empty interface). `JavaScriptOptions` (indentation 2 spaces), `moduleSystem: JsModuleSystem { ESM, CJS }`. `JavaScriptPreset(classPreset)` of `JsClassPreset`; `JavaScriptDefaultPreset` public, group internal. Renderer `JsClassRenderer` (base `JavaScriptRenderer`), internal constructor. Type mapping all `""`, every model type safe. Constraints: `JsModelNameConstraints`/`JsPropertyKeyConstraints` + `javaScript*Constraint(...)`; enum key/value constraints identity, constant constraint `null`; `JavaScriptDefaultTypeMapping`/`JavaScriptDefaultConstraints`. Preset factory `javaScriptCommonPreset(JsCommonPresetOptions(marshalling, example))`; unmarshal branch for referenced enums dropped (JS splits only objects). Non-object root models: warning via `options.logger`, empty output. `JavaScriptFileGenerator` → phase 6. Q140, Q141.
- M5.001/M5.002 C++: same shape as M5.025 Scala. `CplusplusGenerator(options, inputProcessor)`; no complete-model options (upstream empty interface) -> `CO = Unit` + `generateCompleteModels(input)`/`generateCompleteModelsResolvingRefs(input)` overloads. `CplusplusOptions` (indentation 2 spaces, `namespace = "AsyncapiModels"`; reserved-keyword namespace = `IllegalArgumentException` in `render`, like upstream). `CplusplusPreset(classPreset, enumPreset)` of `CplusplusClassPreset` (`property`; upstream `ctor` hook never run: dropped), `CplusplusEnumPreset` (`item`). Renderers `CplusplusClassRenderer`/`CplusplusEnumRenderer` (base `CplusplusRenderer`), internal constructors; `renderClass`/`renderEnum` folded into `render`. Constraints: `Cplusplus*Constraints` + `cplusplus*Constraint(...)`; `CplusplusDefaultTypeMapping`/`CplusplusDefaultConstraints`, `cplusplusConstantConstraint()`. No built-in presets upstream. Q160–Q162.
- M6.001–M6.014 file output: no `<Lang>FileGenerator` subclasses (generators are final) and no `AbstractFileGenerator` interface: `AbstractGenerator.generateToFiles(input, outputDirectory, completeOptions)` (+ suspend `generateToFilesResolvingRefs`) and per-language `generateToFiles(input, outputDirectory)` default-options overload; file name = internal `outputFileName` hook (upstream names: `<name>.java`, Go `toSnakeCase`, Python/Rust `snakeCase`). Rust `generateToPackage(input, dir, completeOptions)` (+ `…ResolvingRefs`) writes `src/*.rs` + `Cargo.toml`/`src/lib.rs`. Sync (D8), `ensureFilesWritten` dropped. Writer = internal `expect fun writeToFileSystem(directory, relativePath, content)` (JVM `java.nio.file`, JS Node `fs` sync; creates parents, overwrites) behind internal `FileWriter` (tests inject one); `FileHelpers` not public.
