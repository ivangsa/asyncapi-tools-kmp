package com.asyncapi.kmp.modelina.generators.blood

import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import com.asyncapi.kmp.modelina.render.AbstractRenderer
import com.asyncapi.kmp.modelina.render.CommonPreset

internal const val OUT: String = "mut out, mut at"
internal const val BAD: String = "fails { std.json.Bad }"

/** `std.json.put` of [text]. */
internal fun put(text: String): String = "std.json.put($OUT, ${bloodString(text)})"

/** Common renderer for Blood types. */
public abstract class BloodRenderer<R : BloodRenderer<R, P, M>, P : CommonPreset<R, M>, M : ConstrainedMetaModel> internal constructor(
    options: BloodOptions,
    presets: List<P>,
    model: M,
    inputModel: InputMetaModel,
    public val dependencyManager: BloodDependencyManager,
) : AbstractRenderer<BloodOptions, R, P, M>(options, presets, model, inputModel) {
    /** [text] as `///` lines. */
    public fun renderComments(text: String): String = docComment(text)

    /** `@derive(...)` of [traits], in order. */
    public fun renderDerive(traits: String): String = "@derive($traits)"

    /** `pub enum` or `pub struct` [header] with [items]: on one line if they are short and have no comment or attribute. */
    internal fun renderBody(header: String, items: List<String>, separator: String = ","): String {
        val line = "$header { ${items.joinToString("$separator ")} }"
        if (items.none { '\n' in it || "///" in it } && line.length <= MAX_LINE) return line
        return (listOf("$header {") + items.flatMap { (it + separator).split('\n') }.indented() + "}").joinToString("\n")
    }

    /**
     * A hand-written `std.Json`: [toJson] writes `x` and [fromJson] reads a value at `bytes[at]`.
     *
     * @param readerDoc comment of the reader
     */
    internal fun renderJsonImpl(toJson: List<String>, fromJson: List<String>, readerDoc: String? = null): String {
        val name = model.name
        val lines = listOf("impl std.Json for $name {") + (
            listOf("fn to_json(x: $name, mut out: [u8], mut at: u64) {") + toJson.indented() + "}" +
                "fn from_json(bytes: [u8], mut at: u64) -> $name $BAD { std.Json.from_json_at(bytes, mut at, 0)? }" +
                listOfNotNull(readerDoc?.let { "/// $it" }) +
                "fn from_json_at(bytes: [u8], mut at: u64, depth: u64) -> $name $BAD {" + fromJson.indented() + "}" +
                "fn absent() -> $name $BAD { fail std.json.Bad { at: 0, expected: ${bloodString(name)}, found: .Missing } }"
            ).indented() + "}"
        return lines.joinToString("\n")
    }

    /** The non-empty [parts], the first two separated by a line break and the others by an empty line. */
    internal fun renderParts(head: List<String>, vararg parts: String): String =
        (listOf(renderBlock(head)) + parts).filter { it.isNotEmpty() }.joinToString("\n\n")

    private companion object {
        const val MAX_LINE = 100
    }
}
