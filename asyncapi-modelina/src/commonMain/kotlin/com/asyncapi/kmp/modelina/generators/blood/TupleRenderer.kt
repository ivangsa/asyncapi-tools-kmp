package com.asyncapi.kmp.modelina.generators.blood

import com.asyncapi.kmp.modelina.metamodel.ConstrainedTupleModel
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import com.asyncapi.kmp.modelina.render.PresetArgs

/** Renderer for tuples: a struct with `item0`, `item1`, ... that reads and writes a JSON array (Blood tuples have no JSON). */
public class BloodTupleRenderer internal constructor(
    options: BloodOptions,
    presets: List<BloodTuplePreset>,
    model: ConstrainedTupleModel,
    inputModel: InputMetaModel,
    dependencyManager: BloodDependencyManager,
) : BloodRenderer<BloodTupleRenderer, BloodTuplePreset, ConstrainedTupleModel>(options, presets, model, inputModel, dependencyManager) {
    private val items = model.tuple.sortedBy { it.index }.mapIndexed { index, item -> "item$index" to valueType(item.value) }

    public fun defaultSelf(): String {
        val struct = if (items.isEmpty()) "pub struct ${model.name} {}"
        else renderBody("pub struct ${model.name}", items.map { (name, type) -> "pub $name: $type" })
        return renderParts(
            listOf(renderDerive(runDerivePreset()), struct),
            renderJsonImpl(renderWriter(), renderReader()),
            if (items.isEmpty()) "" else renderNext(),
            runAdditionalContentPreset(),
        )
    }

    public fun runDerivePreset(): String = runPreset({ it.derive }) { PresetArgs(model, inputModel, renderer, it) }

    private fun renderWriter(): List<String> = listOf(put("[")) + items.flatMapIndexed { index, (name, _) ->
        listOfNotNull(if (index > 0) put(",") else null, "std.Json.to_json(x.$name, $OUT)")
    } + put("]")

    private val expected = bloodString(if (items.size == 1) "1 item" else "${items.size} items")

    private fun renderReader(): List<String> = listOf(
        "let start = std.json.skip_ws(bytes, at)",
        "std.json.skip_value_at(bytes, mut at, depth)?",
        "let array = std.json.Pull.new(bytes[start..at])",
        "array.enter_array()?",
    ) + items.map { (name, type) -> "let $name: $type = ${model.name}.next(mut array, bytes, start, depth)?" } +
        "if array.next_elem_kind()? is .Some(_) { fail std.json.Bad { at: start + array.offset(), expected: $expected, found: .Other } }" +
        if (items.isEmpty()) "${model.name} {}" else "${model.name} { ${items.joinToString { it.first }} }"

    private fun renderNext(): String = """
        priv fn ${model.name}.next<T: std.Json>(mut array: std.json.Pull, bytes: [u8], start: u64, depth: u64) -> T $BAD {
            let .Some(_) = array.next_elem_kind()? else { fail std.json.Bad { at: start + array.offset(), expected: $expected, found: .CloseList } }
            let item_at = start + array.offset()
            array.skip_value()?
            std.Json.from_json_at(bytes, mut item_at, depth + 1)?
        }
    """.trimIndent()
}

internal val BloodDefaultTuplePreset: BloodTuplePreset = BloodTuplePreset(
    self = { it.renderer.defaultSelf() },
    derive = { "Eq, Show" },
)
