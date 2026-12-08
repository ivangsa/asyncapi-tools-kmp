package com.asyncapi.kmp.handlebars.spec

import com.asyncapi.kmp.handlebars.BlockOptions
import com.asyncapi.kmp.handlebars.DataFrame
import com.asyncapi.kmp.handlebars.Helper
import com.asyncapi.kmp.handlebars.HelperOptions
import com.asyncapi.kmp.handlebars.Partial
import com.asyncapi.kmp.handlebars.SafeString
import com.asyncapi.kmp.handlebars.TemplateBlock
import com.asyncapi.kmp.handlebars.parser.jsNumberToString
import com.asyncapi.kmp.handlebars.runtime.ProgramBlock
import com.asyncapi.kmp.handlebars.runtime.Undefined
import com.asyncapi.kmp.handlebars.runtime.escapeExpression
import com.asyncapi.kmp.handlebars.runtime.isJsFalsy
import com.asyncapi.kmp.handlebars.runtime.lookupOwn

/**
 * Binds `{"$fn", "src"}` nodes to [Helper] or [Partial]. Bodies are the handlebars.js spec functions.
 * One implementation is shared by every case whose source normalizes to the same statement.
 * `{"$cycle":true}` is stitched to the input root (the only cycles the fixtures record).
 */
internal fun bindCase(case: SpecCase): BoundCase {
    val input = stitchCycles(transform(case.id, "input", case.input))
    return BoundCase(
        input = input,
        helpers = asMap(transform(case.id, "helpers", case.helpers)),
        partials = asMap(transform(case.id, "partials", case.partials)),
        compileOptions = asMap(transform(case.id, "compileOptions", case.compileOptions)),
        runtimeOptions = asMap(transform(case.id, "runtimeOptions", case.runtimeOptions)),
    )
}

internal class BoundCase(
    val input: Any?,
    val helpers: Map<String, Any?>,
    val partials: Map<String, Any?>,
    val compileOptions: Map<String, Any?>,
    val runtimeOptions: Map<String, Any?>,
)

private fun transform(caseId: String, path: String, value: Any?): Any? {
    val decoded = decodeJs(value)
    return bindNode(caseId, path, decoded)
}

private fun bindNode(caseId: String, path: String, value: Any?): Any? = when (value) {
    is Map<*, *> -> when {
        value.containsKey("\$fn") -> {
            val src = value["src"] as? String ?: throw SpecBindException("$caseId $path: function without src")
            compileFn(caseId, path, src)
        }
        value.containsKey("\$cycle") || value.containsKey("\$instance") || value.containsKey("\$regex") -> value
        else -> {
            val out = LinkedHashMap<String, Any?>()
            for ((key, child) in value) {
                if (key is String) out[key] = bindNode(caseId, if (path.isEmpty()) key else "$path.$key", child)
            }
            out
        }
    }
    is List<*> -> {
        val out = ArrayList<Any?>(value.size)
        for (i in value.indices) out.add(bindNode(caseId, "$path[$i]", value[i]))
        out
    }
    else -> value
}

/** Cycle markers point at the value that was already on the encode stack. In these fixtures that is the input root. */
private fun stitchCycles(root: Any?): Any? {
    fun walk(node: Any?) {
        when (node) {
            is MutableMap<*, *> -> {
                @Suppress("UNCHECKED_CAST")
                val map = node as MutableMap<String, Any?>
                for ((key, child) in map.toList()) {
                    if (child is Map<*, *> && child.containsKey("\$cycle")) map[key] = root else walk(child)
                }
            }
            is MutableList<*> -> {
                @Suppress("UNCHECKED_CAST")
                val list = node as MutableList<Any?>
                for (i in list.indices) {
                    val child = list[i]
                    if (child is Map<*, *> && child.containsKey("\$cycle")) list[i] = root else walk(child)
                }
            }
        }
    }
    walk(root)
    return root
}

@Suppress("UNCHECKED_CAST")
private fun asMap(value: Any?): Map<String, Any?> = value as? Map<String, Any?> ?: emptyMap()

private fun compileFn(caseId: String, path: String, src: String): Any {
    val body = bodyOf(src)
    if (path.startsWith("partials.")) return partialFor(caseId, path, body)
    val stmt = body.removeSuffix(";").trim()
    exactHelper(stmt)?.let { return it }
    containsHelper(body)?.let { return it }
    throw SpecBindException("$caseId $path unbound: $stmt")
}

private fun bodyOf(src: String): String {
    val n = src.replace(Regex("\\s+"), " ").trim()
    val open = n.indexOf('{')
    val close = n.lastIndexOf('}')
    if (open < 0 || close <= open) return n
    return n.substring(open + 1, close).trim()
}

private fun partialFor(caseId: String, path: String, body: String): Partial = when {
    body.contains("context.name") -> Partial { ctx ->
        val map = ctx as? Map<*, *> ?: return@Partial ""
        "${map["name"]} (${map["url"]}) "
    }
    body.contains("return null") -> Partial { null }
    body.contains("return 'fail'") -> Partial { "fail" }
    else -> throw SpecBindException("$caseId $path unbound partial: $body")
}

private fun exactHelper(stmt: String): Helper? = when (stmt) {
    "" -> Helper { _, _ -> null }
    "return 'Awesome'" -> Helper { _, _ -> "Awesome" }
    "return 'undefined!'" -> Helper { _, _ -> "undefined!" }
    "return 'null!'" -> Helper { _, _ -> "null!" }
    "return 'bar'" -> Helper { _, _ -> "bar" }
    "return 'winning'" -> Helper { _, _ -> "winning" }
    "return 'fail'" -> Helper { _, _ -> "fail" }
    "return 'dude'" -> Helper { _, _ -> "dude" }
    "return 'missing'" -> Helper { _, _ -> "missing" }
    "return 'world'" -> Helper { _, _ -> "world" }
    "return 'helpers'" -> Helper { _, _ -> "helpers" }
    "return 'helper'" -> Helper { _, _ -> "helper" }
    "return 'foo'" -> Helper { _, _ -> "foo" }
    "return 'blah'" -> Helper { _, _ -> "blah" }
    "return 'hello'" -> Helper { _, _ -> "hello" }
    "return 'LOL'" -> Helper { _, _ -> "LOL" }
    "return 'BORK'" -> Helper { _, _ -> "BORK" }
    "return 'WITH'" -> Helper { _, _ -> "WITH" }
    "return 'VIEW'" -> Helper { _, _ -> "VIEW" }
    "return 'functionInData'" -> Helper { _, _ -> "functionInData" }
    "return true" -> Helper { _, _ -> true }
    "return false" -> Helper { _, _ -> false }
    "return this" -> Helper { ctx, _ -> ctx }
    "return this.more" -> Helper { ctx, _ -> own(ctx, "more") }
    "return this.world" -> Helper { ctx, _ -> own(ctx, "world") }
    "return this.foo" -> Helper { ctx, _ -> own(ctx, "foo") }
    "return this.bar" -> Helper { ctx, _ -> own(ctx, "bar") }
    "return context", "return value", "return arg" -> Helper { _, options -> options.params.firstOrNull() }
    "return 'bar ' + value" -> Helper { _, options -> "bar ${jsToString(options.params.firstOrNull())}" }
    "return 'bar' + arg" -> Helper { _, options -> "bar${jsToString(options.params.firstOrNull())}" }
    "return options.fn(this)" -> Helper { ctx, options -> options.fn!!.apply(ctx, null) }
    "return options.fn()" -> Helper { _, options -> options.fn!!.apply(null, null) }
    "return options.fn(context)" -> Helper { _, options -> options.fn!!.apply(options.params.firstOrNull(), null) }
    "return options.fn({ text: 'GOODBYE' })" -> Helper { _, options ->
        options.fn!!.apply(mapOf("text" to "GOODBYE"), null)
    }
    "return options.fn({ exclaim: '?' })" -> Helper { _, options ->
        options.fn!!.apply(mapOf("exclaim" to "?"), null)
    }
    "return block.fn('')" -> Helper { _, options -> options.fn!!.apply("", null) }
    "return block.inverse('')" -> Helper { _, options -> options.inverse!!.apply("", null) }
    "return value + ''" -> Helper { _, options -> jsToString(options.params.firstOrNull()) }
    "return 'Hello ' + noun", "return 'Hello ' + param" -> Helper { _, options ->
        "Hello ${jsToString(options.params.firstOrNull())}"
    }
    "return 'Hello ' + options.hash.noun" -> Helper { _, options ->
        "Hello ${jsToString(options.hash["noun"])}"
    }
    "return options.data.adjective + ' ' + this.noun" -> Helper { ctx, options ->
        "${jsToString(frameGet(options.data, "adjective"))} ${jsToString(own(ctx, "noun"))}"
    }
    "return options.data.adjective + ' ' + noun + (this.exclaim ? '!' : '')" -> Helper { ctx, options ->
        val bang = if (isJsFalsy(own(ctx, "exclaim"))) "" else "!"
        "${jsToString(frameGet(options.data, "adjective"))} ${jsToString(options.params.firstOrNull())}$bang"
    }
    "return options.data.adjective + ' world' + (this.exclaim ? '!' : '')" -> Helper { ctx, options ->
        val bang = if (isJsFalsy(own(ctx, "exclaim"))) "" else "!"
        "${jsToString(frameGet(options.data, "adjective"))} world$bang"
    }
    "return options.data.adjective + ' ' + thing + (this.exclaim || '')" -> Helper { ctx, options ->
        val suffix = if (isJsFalsy(own(ctx, "exclaim"))) "" else jsToString(own(ctx, "exclaim"))
        "${jsToString(frameGet(options.data, "adjective"))} ${jsToString(options.params.firstOrNull())}$suffix"
    }
    "return 'Goodbye ' + cruel + ' ' + world" -> Helper { _, options ->
        "Goodbye ${jsToString(options.params.getOrNull(0))} ${jsToString(options.params.getOrNull(1))}"
    }
    "return a + '-' + b" -> Helper { _, options ->
        "${jsToString(options.params.getOrNull(0))}-${jsToString(options.params.getOrNull(1))}"
    }
    "return a + b" -> Helper { _, options ->
        jsToString(options.params.getOrNull(0)) + jsToString(options.params.getOrNull(1))
    }
    "return x === y" -> Helper { _, options -> jsSame(options.params.getOrNull(0), options.params.getOrNull(1)) }
    "return val + val" -> Helper { _, options ->
        val v = options.params.firstOrNull()
        jsToString(v) + jsToString(v)
    }
    "return 'val is ' + val" -> Helper { _, options -> "val is ${jsToString(options.params.firstOrNull())}" }
    "return [element]" -> Helper { _, options -> listOf(options.params.firstOrNull()) }
    else -> null
}

private fun containsHelper(body: String): Helper? = when {
    body.contains("_undefined === undefined") -> Helper { _, options ->
        val undef = options.params.getOrNull(0) === Undefined
        val isNull = options.params.getOrNull(1) == null
        "$undef $isNull object"
    }
    body.contains("SafeString(\"&'") -> Helper { _, _ -> SafeString("&'\\<>") }
    body.contains("first: 'Alan'") -> Helper { _, _ -> mapOf("first" to "Alan", "last" to "Johnson") }
    body.contains("frame.depth") -> Helper { ctx, options ->
        val frame = DataFrame.create(options.data)
        val depth = frameGet(options.data, "depth")
        frame["depth"] = (if (depth is Number) depth.toInt() else 0) + 1
        options.fn!!.apply(ctx, BlockOptions(data = frame))
    }
    body.contains("createFrame") -> Helper { ctx, options ->
        val frame = DataFrame.create(options.data)
        for ((key, value) in options.hash) frame[key] = value
        options.fn!!.apply(ctx, BlockOptions(data = frame))
    }
    body.contains("adjective: 'sad'") -> Helper { _, options ->
        val frame = DataFrame.create(null)
        frame["adjective"] = "sad"
        val ctx = if (body.contains("zomg")) mapOf("exclaim" to "?", "zomg" to "world") else mapOf("exclaim" to "?")
        options.fn!!.apply(ctx, BlockOptions(data = frame))
    }
    body.contains("accessData") -> Helper { _, options ->
        jsToString(frameGet(options.data, "accessData")) + " " + options.fn!!.apply(mapOf("exclaim" to "?"), null)
    }
    body.contains("/people/") -> Helper { ctx, options ->
        "<a href=\"/people/${jsToString(own(ctx, "id"))}\">" + options.fn!!.apply(ctx, null) + "</a>"
    }
    body.contains("this.name") && body.contains("options.fn(this)") -> Helper { ctx, options ->
        "<a href=\"${jsToString(own(ctx, "name"))}\">" + options.fn!!.apply(ctx, null) + "</a>"
    }
    body.contains("this.url") && body.contains("options.fn(this)") -> Helper { ctx, options ->
        val prefix = jsToString(options.params.firstOrNull())
        "<a href=\"$prefix/${jsToString(own(ctx, "url"))}\">" + options.fn!!.apply(ctx, null) + "</a>"
    }
    body.contains("this.url") -> Helper { ctx, options ->
        val prefix = jsToString(options.params.firstOrNull())
        "<a href=\"$prefix/${jsToString(own(ctx, "url"))}\">${jsToString(own(ctx, "text"))}</a>"
    }
    body.contains("'<form>'") -> Helper { ctx, options ->
        val inner = if (body.contains("options.fn(context)")) options.params.firstOrNull() else ctx
        "<form>" + options.fn!!.apply(inner, null) + "</form>"
    }
    body.contains("var byes") -> Helper { ctx, options ->
        val target: Any? = if (body.contains("options.fn({})")) emptyMap<String, Any?>() else ctx
        buildString {
            for (bye in listOf("Goodbye", "goodbye", "GOODBYE")) {
                append(bye)
                append(' ')
                append(options.fn!!.apply(target, null))
                append("! ")
            }
        }
    }
    body.contains("context.length") -> Helper { ctx, options ->
        val items = options.params.firstOrNull() as? List<*>
        if (items != null && items.isNotEmpty()) {
            buildString {
                append("<ul>")
                for (item in items) {
                    append("<li>")
                    append(options.fn!!.apply(item, null))
                    append("</li>")
                }
                append("</ul>")
            }
        } else {
            "<p>${options.inverse!!.apply(ctx, null)}</p>"
        }
    }
    body.contains("arguments[arguments.length - 1].name") -> {
        val prefix = when {
            body.contains("'helper missing: '") -> "helper missing: "
            body.contains("'missing: '") -> "missing: "
            else -> "ran: "
        }
        Helper { _, options -> prefix + options.name }
    }
    body.contains("options.name === 'link_to'") -> Helper { _, options ->
        if (options.name != "link_to") {
            null
        } else if (body.contains("winning")) {
            SafeString("<a>winning</a>")
        } else {
            SafeString("<a>${jsToString(options.params.firstOrNull())}</a>")
        }
    }
    body.contains("return typeof") -> Helper { _, options -> jsTypeof(options.params.firstOrNull()) }
    body.contains("truthiness()") -> Helper { ctx, _ ->
        val fn = own(ctx, "truthiness")
        if (fn is Helper) fn.apply(ctx, HelperOptions("", emptyList(), emptyMap(), null, null, null)) else fn
    }
    body.contains("this.goodbye.toUpperCase()") -> Helper { ctx, options ->
        val word = jsUpper(own(ctx, "goodbye"))
        if (body.contains("options.fn(this)")) word + options.fn!!.apply(ctx, null) else word
    }
    body.contains("world.toUpperCase()") -> Helper { _, options ->
        "cruel " + jsUpper(options.params.firstOrNull())
    }
    body.contains("value++") -> {
        val seq = intArrayOf(1)
        Helper { _, options ->
            val params = if (blockCount(options.fn) == 1) listOf<Any?>(seq[0]++, seq[0]++) else null
            options.fn!!.apply(mapOf("value" to "bar"), BlockOptions(blockParams = params))
        }
    }
    body.contains("blockParams") -> Helper { ctx, options ->
        val n = blockCount(options.fn)
        if (n != 1) {
            "fail blockParams=$n"
        } else {
            val target: Any? = when {
                body.contains("options.fn(this,") -> ctx
                body.contains("options.fn({},") -> emptyMap<String, Any?>()
                else -> mapOf("value" to "bar")
            }
            options.fn!!.apply(target, BlockOptions(blockParams = listOf(1, 2)))
        }
    }
    body.contains("lookupProperty") -> Helper { ctx, options -> options.lookupProperty(ctx, "testProperty") }
    body.contains("typeof bool1 !== 'boolean'") -> Helper { _, options ->
        val times = options.params.getOrNull(1)
        val b1 = options.params.getOrNull(2)
        val b2 = options.params.getOrNull(3)
        "Hello ${jsToString(options.params.firstOrNull())} ${if (times is Number) jsToString(times) else "NaN"} times: " +
            "${if (b1 is Boolean) jsToString(b1) else "NaB"} ${if (b2 is Boolean) jsToString(b2) else "NaB"}"
    }
    body.contains("typeof times !== 'number'") -> Helper { _, options ->
        val first = options.params.getOrNull(0)
        val times = if (first is Number) jsToString(first) else "NaN"
        if (body.contains("times2")) {
            val second = options.params.getOrNull(1)
            val times2 = if (second is Number) jsToString(second) else "NaN"
            "Hello $times $times2 times"
        } else {
            "Hello $times times"
        }
    }
    body.contains("options.hash.print === true") -> Helper { ctx, options ->
        when (options.hash["print"]) {
            true -> "GOODBYE ${jsToString(options.hash["cruel"])} " +
                if (body.contains("options.fn")) options.fn!!.apply(ctx, null) else jsToString(options.hash["world"])
            false -> "NOT PRINTING"
            else -> "THIS SHOULD NOT HAPPEN"
        }
    }
    body.contains("options.hash.times") -> Helper { ctx, options ->
        val mid = if (body.contains("options.fn")) options.fn!!.apply(ctx, null) else jsToString(options.hash["world"])
        "GOODBYE ${jsToString(options.hash["cruel"])} $mid ${jsToString(options.hash["times"])} TIMES"
    }
    body.contains("greeting: 'Goodbye'") -> Helper { _, options ->
        options.fn!!.apply(
            mapOf(
                "greeting" to "Goodbye",
                "adj" to options.params.getOrNull(0),
                "noun" to options.params.getOrNull(1),
            ),
            null,
        )
    }
    body.contains("HELP ME MY BOSS") -> Helper { ctx, options ->
        val text = "HELP ME MY BOSS ${jsToString(options.params.getOrNull(0))} ${jsToString(options.params.getOrNull(1))}"
        if (options.fn != null) "$text: ${options.fn.apply(ctx, null)}" else text
    }
    body.contains("hashTypes.desire") -> Helper { _, options ->
        val hashTypes = options.hashTypes
        val ok = options.params.firstOrNull() == "he.says" &&
            options.types?.getOrNull(0) == "PathExpression" &&
            hashTypes != null &&
            hashTypes["desire"] == "StringLiteral" &&
            hashTypes["noun"] == "PathExpression" &&
            hashTypes["bool"] == "BooleanLiteral" &&
            options.hash["desire"] == "need" &&
            options.hash["noun"] == "dad.joke" &&
            options.hash["bool"] == true
        if (ok) "Helper called" else "fail hashTypes=${options.hashTypes} hash=${options.hash} params=${options.params}"
    }
    body.contains("'StringLiteral'") -> Helper { _, options ->
        val types = options.types
        val ok = types != null &&
            types.getOrNull(0) == "StringLiteral" &&
            types.getOrNull(1) == "PathExpression" &&
            types.getOrNull(2) == "BooleanLiteral" &&
            options.params.getOrNull(0) == "need" &&
            options.params.getOrNull(1) == "dad.joke" &&
            options.params.getOrNull(2) == true &&
            options.params.getOrNull(3) == false
        if (ok) "Helper called" else "fail types=$types params=${options.params}"
    }
    body.contains("equal(bar, '@bar')") -> Helper { _, options ->
        if (options.params.firstOrNull() == "@bar" && options.types?.getOrNull(0) == "PathExpression") {
            "Foo!"
        } else {
            "fail @bar param=${options.params.firstOrNull()} types=${options.types}"
        }
    }
    body.contains("'SubExpression'") && body.contains("return a + b") -> Helper { _, options ->
        val types = options.types
        val ok = options.params.firstOrNull() == "foo" &&
            types?.size == 2 && types[0] == "SubExpression" && types[1] == "PathExpression"
        if (ok) {
            "foo${jsToString(options.params.getOrNull(1))}"
        } else {
            "fail snog types=$types params=${options.params}"
        }
    }
    body.contains("inner helper") -> Helper { _, options ->
        val types = options.types
        if (types?.size == 1 && types[0] == "PathExpression") {
            options.params.firstOrNull()
        } else {
            "fail blorg types=$types params=${options.params}"
        }
    }
    body.contains("hashTypes.fun") -> Helper { _, options ->
        if (options.hashTypes?.get("fun") == "SubExpression") {
            "val is ${jsToString(options.hash["fun"])}"
        } else {
            "fail hashTypes=${options.hashTypes}"
        }
    }
    body.contains("theOther") -> Helper { _, options ->
        "val is ${jsToString(options.params.getOrNull(0))}, ${jsToString(options.params.getOrNull(1))} and ${jsToString(options.params.getOrNull(2))}"
    }
    body.contains("options.hash.fun") -> Helper { _, options -> "val is ${jsToString(options.hash["fun"])}" }
    body.contains("lastOptions") -> {
        var last: HelperOptions? = null
        Helper { _, options ->
            if (last != null && last === options) throw IllegalStateException("options hash was reused")
            last = options
            jsSame(options.params.getOrNull(0), options.params.getOrNull(1))
        }
    }
    body.contains("aria-label") -> Helper { _, options ->
        val aria = escapeExpression(options.hash["aria-label"])
        val placeholder = escapeExpression(options.hash["placeholder"])
        SafeString("<input aria-label=\"$aria\" placeholder=\"$placeholder\" />")
    }
    body.contains("SafeString(defaultString)") -> Helper { _, options ->
        SafeString(jsToString(options.params.firstOrNull()))
    }
    body.contains("SafeString(options.fn())") -> Helper { _, options -> SafeString(options.fn!!.apply(null, null)) }
    body.contains("options.fn() + a + b + c") -> Helper { _, options ->
        jsToString(options.fn!!.apply(null, null)) +
            jsToString(options.params.getOrNull(0)) +
            jsToString(options.params.getOrNull(1)) +
            jsToString(options.params.getOrNull(2))
    }
    body.contains("for (var name in this)") -> Helper { ctx, _ ->
        when {
            ctx is Map<*, *> && ctx.isNotEmpty() -> "found"
            ctx is List<*> && ctx.isNotEmpty() -> "found"
            ctx is String && ctx.isNotEmpty() -> "found"
            ctx == "bat" -> "found"
            else -> "not"
        }
    }
    body.contains("if (conditional)") -> Helper { ctx, options ->
        val cond = options.params.firstOrNull()
        if (isJsFalsy(cond)) options.inverse!!.apply(ctx, null) else options.fn!!.apply(ctx, null)
    }
    body.contains("options.hash.length") -> Helper { _, options -> options.hash["length"] }
    body.contains("'value' in options.hash") -> Helper { _, options ->
        if (options.hash.containsKey("value") && options.hash["value"] === Undefined) "success" else "fail hash=${options.hash}"
    }
    else -> null
}

private fun blockCount(fn: TemplateBlock?): Int = (fn as? ProgramBlock)?.declaredBlockParams ?: 0

private fun own(ctx: Any?, name: String): Any? = lookupOwn(ctx, name)

private fun frameGet(data: DataFrame?, key: String): Any? {
    if (data == null || !data.contains(key)) return Undefined
    return data[key]
}

private fun jsToString(value: Any?): String = when {
    value == null -> "null"
    value === Undefined -> "undefined"
    value is String -> value
    value is SafeString -> value.string
    value is Boolean -> if (value) "true" else "false"
    value is Number -> jsNumberToString(value.toDouble())
    value is List<*> -> value.joinToString(",") { if (it == null || it === Undefined) "" else jsToString(it) }
    else -> "[object Object]"
}

private fun jsUpper(value: Any?): String = buildString {
    for (c in jsToString(value)) append(c.uppercaseChar())
}

private fun jsTypeof(value: Any?): String = when {
    value === Undefined -> "undefined"
    value == null -> "object"
    value is String -> "string"
    value is Number -> "number"
    value is Boolean -> "boolean"
    value is Helper || value is Partial -> "function"
    else -> "object"
}

private fun jsSame(a: Any?, b: Any?): Boolean {
    if (a === b) return true
    if (a === Undefined && b === Undefined) return true
    if (a is Number && b is Number) return a.toDouble() == b.toDouble()
    if (a is Boolean && b is Boolean) return a == b
    if (a is String && b is String) return a == b
    return false
}
