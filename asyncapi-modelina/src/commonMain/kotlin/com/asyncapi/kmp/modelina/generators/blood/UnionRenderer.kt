package com.asyncapi.kmp.modelina.generators.blood

import com.asyncapi.kmp.modelina.jscompat.jsonStringify
import com.asyncapi.kmp.modelina.metamodel.ConstrainedAnyModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedDictionaryModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedUnionModel
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import com.asyncapi.kmp.modelina.render.PresetArgs

/** Renderer for unions: an enum with one variant for each type, whose JSON is the JSON of the variant. */
public class BloodUnionRenderer internal constructor(
    options: BloodOptions,
    presets: List<BloodUnionPreset>,
    model: ConstrainedUnionModel,
    inputModel: InputMetaModel,
    dependencyManager: BloodDependencyManager,
) : BloodRenderer<BloodUnionRenderer, BloodUnionPreset, ConstrainedUnionModel>(options, presets, model, inputModel, dependencyManager) {
    internal val variants: List<UnionVariant> = unionVariants(model, options.logger)
    private val dispatch: Dispatch? = dispatchOf(model, variants, options)
    private val name = model.name

    public fun defaultSelf(): String {
        val enum = renderBody("pub enum $name", variants.map { "${it.name} { value: ${it.type} }" })
        val head = listOf(renderDerive(runDerivePreset()), enum)
        if (dispatch != null) {
            val doc = "`${dispatch.key}` says which one it is.".filter { it >= ' ' }
            return renderParts(
                head,
                renderJsonImpl(renderTaggedWriter(dispatch), renderTaggedReader(dispatch), doc),
                if (dispatch.arms.any { it.addsKey() }) renderPutTagged() else "",
                runAdditionalContentPreset(),
            )
        }
        val steps = untaggedSteps(model, variants, options.logger)
        val tries = steps.flatMap { it.tries }
        return renderParts(
            head,
            renderJsonImpl(renderWriter(), renderUntaggedReader(steps), untaggedDoc(steps)),
            if (tries.any { it.foreign.isNotEmpty() }) renderHasAny() else "",
            if (tries.any { it.strict }) renderHasOther() else "",
            runAdditionalContentPreset(),
        )
    }

    public fun runDerivePreset(): String = runPreset({ it.derive }) { PresetArgs(model, inputModel, renderer, it) }

    private fun matchX(arm: (UnionVariant) -> String): List<String> =
        listOf("match x {") + variants.map { ".${it.name}(v) => ${arm(it)}," }.indented() + "}"

    private fun renderWriter(): List<String> = matchX { "std.Json.to_json(v, $OUT)" }

    // With a discriminator

    /** The struct may not have the key, and it can only have one value. */
    private fun DispatchArm.addsKey(): Boolean = key == TagKey.UNDECLARED || (key == TagKey.OPTIONAL && values.size == 1 && !isPatch())

    private fun DispatchArm.isPatch(): Boolean = (variant.target as ConstrainedObjectModel).namedProperties()
        .any { it.propertyName == field && presenceOf(it) == FieldPresence.PATCH }

    private fun renderTaggedWriter(dispatch: Dispatch): List<String> = matchX { variant ->
        val arm = dispatch.arms.first { it.variant === variant }
        val tag = bloodString("${jsonStringify(dispatch.key)}:${jsonStringify(arm.values.first())}")
        val plain = "std.Json.to_json(v, $OUT)"
        val tagged = "$name.put_tagged($OUT, $tag, v)"
        when {
            !arm.addsKey() -> plain
            arm.key == TagKey.UNDECLARED -> tagged
            else -> "if v.${arm.field} is .Some(_) { $plain } else { $tagged }"
        }
    }

    private fun renderTaggedReader(dispatch: Dispatch): List<String> {
        val key = bloodString(dispatch.key)
        val arms = dispatch.arms.flatMap { arm ->
            val pattern = arm.values.joinToString(" | ") { bloodString(it) }
            val read = "std.Json.from_json_at(bytes, mut at, depth)?"
            val map = (arm.variant.target as ConstrainedObjectModel).additionalProperties()
            if (arm.key == TagKey.UNDECLARED && map != null) {
                // Its writer adds the key.
                listOf(
                    "$pattern => {",
                    "    let value: ${arm.variant.type} = $read",
                    "    let _ = value.${map.propertyName}.remove($key)",
                    "    .${arm.variant.name}(value)",
                    "}",
                )
            } else {
                listOf("$pattern => .${arm.variant.name}($read),")
            }
        }
        return listOf(
            "let start = std.json.skip_ws(bytes, at)",
            "match std.json.Cursor.new(bytes[start..bytes.len()]).field($key)?.as_str()? {",
        ) + (arms + "_ => fail std.json.Bad { at: start, field: .Some($key), expected: ${bloodString(name)}, found: .Str },").indented() + "}"
    }

    private fun renderPutTagged(): String = """
        /// Writes the object `x` with one more key, `tag`, that it does not have.
        priv fn $name.put_tagged<T: std.Json>(mut out: [u8], mut at: u64, tag: str, x: T) {
            let text = std.json.encode(x)
            std.json.put(mut out, mut at, "{")
            std.json.put(mut out, mut at, tag)
            if text != "{}" { std.json.put(mut out, mut at, ",") }
            std.json.put(mut out, mut at, text[1..text.len()])
        }
    """.trimIndent()

    // Without one

    private val none = bloodString("a type of `$name`, none matched")
    private val several = bloodString("one type of `$name`, several matched")

    private fun untaggedDoc(steps: List<UnionStep>): String? {
        val guarded = steps.any { step -> step.tries.any { guardOf(it) != null } }
        val ambiguous = steps.any { it.ambiguous }
        return when {
            guarded && ambiguous -> "The only type that fits. A type that would lose a key of the value does not."
            guarded -> "The first type that fits. A type that would lose a key of the value does not."
            ambiguous -> "The only type that fits."
            else -> null
        }
    }

    private fun guardOf(attempt: UnionTry): String? = when {
        attempt.strict -> "!$name.has_other(value, ${keyList(attempt.known)})"
        attempt.foreign.isNotEmpty() -> "!$name.has_any(value, ${keyList(attempt.foreign)})"
        else -> null
    }

    private fun keyList(keys: List<String>): String = keys.joinToString(", ", "[", "]") { bloodString(it) }

    private fun renderUntaggedReader(steps: List<UnionStep>): List<String> {
        val tries = steps.flatMap { it.tries }
        val needsValue = tries.any { guardOf(it) != null }
        val needsEnd = needsValue || steps.any { it.ambiguous }
        val lines = mutableListOf("let start = std.json.skip_ws(bytes, at)")
        if (needsEnd) lines += listOf("std.json.skip_value_at(bytes, mut at, depth)?", "let end = at")
        if (needsValue) lines += "let value = bytes[start..end]"
        var moved = needsEnd
        steps.forEachIndexed { number, step ->
            val found = if (number == 0) "found" else "found${number + 1}"
            if (step.ambiguous) lines += "let $found: Option<$name> = .None"
            step.tries.forEachIndexed { index, attempt ->
                val variant = attempt.variant
                val read = "if (try std.Json.from_json_at<${variant.type}>(bytes, mut at, depth)) is .Ok(v)"
                val body = listOfNotNull(if (moved) "at = start" else null) + if (step.ambiguous) {
                    listOf("$read {") + listOfNotNull(
                        if (index > 0) "if $found.is_some() { fail std.json.Bad { at: start, expected: $several, found: .Other } }" else null,
                        "$found = .Some(.${variant.name}(v))",
                    ).indented() + "}"
                } else {
                    listOf("$read { return .${variant.name}(v) }")
                }
                moved = true
                lines += guardOf(attempt)?.let { listOf("if $it {") + body.indented() + "}" } ?: body
            }
            if (step.ambiguous) lines += listOf("if $found is .Some(one) {", "    at = end", "    return one", "}")
        }
        lines += "at = start"
        // Every object type was passed over, each one for a key of another.
        val objects = tries.filter { it.readsObjects() }
        if (objects.size > 1 && objects.all { it.foreign.isNotEmpty() }) {
            lines += "if ${objects.joinToString(" && ") { "$name.has_any(value, ${keyList(it.foreign)})" }} {"
            lines += "    fail std.json.Bad { at: start, expected: $several, found: .Open }"
            lines += "}"
        }
        lines += "fail std.json.Bad { at: start, expected: $none, found: std.json.lex(bytes, mut at) }"
        return lines
    }

    private fun UnionTry.readsObjects(): Boolean = variant.target.let {
        it is ConstrainedObjectModel || it is ConstrainedDictionaryModel || it is ConstrainedAnyModel || it is ConstrainedUnionModel
    }

    private fun renderHasAny(): String = """
        /// Whether `value` is an object with one of `keys`.
        priv fn $name.has_any(value: [u8], keys: [str]) -> bool {
            let object = std.json.Cursor.new(value)
            for key in keys {
                if (object.get_field(key) ?? .None) is .Some(_) { return true }
            }
            false
        }
    """.trimIndent()

    private fun renderHasOther(): String = """
        /// Whether `value` is an object with a key that is not one of `keys`.
        priv fn $name.has_other(value: [u8], keys: [str]) -> bool {
            let object = std.json.Cursor.new(value)
            while (object.next_field() ?? .None) is .Some(field) {
                let known = false
                for key in keys {
                    if field.key_eq(key) { known = true }
                }
                if !known { return true }
            }
            false
        }
    """.trimIndent()
}

internal val BloodDefaultUnionPreset: BloodUnionPreset = BloodUnionPreset(
    self = { it.renderer.defaultSelf() },
    derive = { "Eq, Show" },
)
