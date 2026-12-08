package com.asyncapi.kmp.handlebars

import com.asyncapi.kmp.handlebars.runtime.Undefined
import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic

/**
 * `@data` frame. Own keys only; [parent] is the `@../` chain. Not a data class (cycles).
 *
 * Upstream: `lib/handlebars/utils.js` `createFrame`.
 */
public class DataFrame internal constructor(
    public val parent: DataFrame?,
) {
    private val values: MutableMap<String, Any?> = LinkedHashMap()

    public operator fun get(key: String): Any? = if (values.containsKey(key)) values[key] else null

    public operator fun set(key: String, value: Any?) {
        values[key] = value
    }

    public fun contains(key: String): Boolean = values.containsKey(key)

    internal fun read(key: String): Any? = if (values.containsKey(key)) values[key] else Undefined

    internal fun ownEntries(): Map<String, Any?> = values

    public companion object {
        /** Copy of [parent]'s own keys, linked so `@../` walks back to it. */
        @JvmStatic
        @JvmOverloads
        public fun create(parent: DataFrame? = null): DataFrame {
            val frame = DataFrame(parent)
            if (parent != null) {
                for ((key, value) in parent.ownEntries()) frame.values[key] = value
            }
            return frame
        }
    }
}
