package com.asyncapi.kmp.generator

import kotlin.jvm.JvmStatic

/**
 * **Slot** (D36): what one rendering of a template covers. Fixed set; [id] is the manifest spelling.
 *
 * Upstream: zenwave-sdk `AbstractAsyncapiGenerator.TemplateType` (`common`, `producer*`, `consumer*`) + D36 additions
 * (`byMessage`, `bySchema`, `byServer`)
 */
public enum class TemplateSlot(public val id: String) {
    /** Once per run. */
    COMMON("common"),
    /** Once if any producer operation. */
    PRODUCER("producer"),
    /** Once per producer **Service**. */
    PRODUCER_BY_SERVICE("producerByService"),
    /** Once per producer operation. */
    PRODUCER_BY_OPERATION("producerByOperation"),
    /** Once per channel of a producer operation. */
    PRODUCER_BY_CHANNEL("producerByChannel"),
    /** Once if any consumer operation. */
    CONSUMER("consumer"),
    /** Once per consumer **Service**. */
    CONSUMER_BY_SERVICE("consumerByService"),
    /** Once per consumer operation. */
    CONSUMER_BY_OPERATION("consumerByOperation"),
    /** Once per channel of a consumer operation. */
    CONSUMER_BY_CHANNEL("consumerByChannel"),
    /** Once per message. */
    BY_MESSAGE("byMessage"),
    /** Once per schema. */
    BY_SCHEMA("bySchema"),
    /** Once per server. */
    BY_SERVER("byServer"),
    ;

    public companion object {
        /** Slot spelled [id] (exact, case-sensitive), `null` when unknown. */
        @JvmStatic
        public fun fromId(id: String): TemplateSlot? = entries.firstOrNull { it.id == id }
    }
}

/**
 * One `templates[]` entry of a **Manifest**: render [template] once per [slot] item into [target].
 *
 * @property slot where the template is rendered
 * @property template path of the template file, relative to the set root (`.hbs` = rendered, else copied as-is); with
 * `{{` an expression rendered once per run with the options (not slot keys), e.g. `producer/{{binder}}/Producer.java.hbs`
 * @property target output path expression (Handlebars, rendered per slot item)
 * @property condition manifest key `when`: expression deciding per slot item whether the entry applies (evaluated by
 * the slot walker); `null` = always
 * @property overwrite `false` keeps an existing target file
 */
public class TemplateEntry internal constructor(
    public val slot: TemplateSlot,
    public val template: String,
    public val target: String,
    public val condition: String?,
    public val overwrite: Boolean,
) {
    override fun toString(): String = "TemplateEntry(slot=${slot.id}, template=$template, target=$target)"
}
