package com.asyncapi.kmp.generator

import com.asyncapi.kmp.generator.markdown.MarkdownHelpers
import com.asyncapi.kmp.generator.sampler.OpenApiSampler
import com.asyncapi.kmp.generator.sampler.SamplerOptions
import com.asyncapi.kmp.handlebars.BlockOptions
import com.asyncapi.kmp.handlebars.DataFrame
import com.asyncapi.kmp.handlebars.Handlebars
import com.asyncapi.kmp.handlebars.Helper
import com.asyncapi.kmp.handlebars.HelperOptions
import com.asyncapi.kmp.modelina.config.ModelinaConfig
import com.asyncapi.kmp.parser.jsonpath.JSONPath
import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic

/**
 * Built-in Handlebars helpers for every template set (D35, D37). [TemplateGenerator] registers one per run, before
 * any extra [HelperLibrary]. Names, parameters and examples: `docs/template-helpers.md`.
 *
 * Arguments are map-contract values (maps, lists, primitives). Document nodes are compared and stored by identity.
 * A missing argument, a null, or a value of the wrong kind yields an empty result or `false`; helpers do not throw.
 * Calling convention is Handlebars: every argument is a parameter (`options.params`); `this` is the current context.
 *
 * [models] is the set's Modelina config. [typeName] then returns the type name that generator emits. Without it,
 * [typeName] is the language-neutral Pascal name (no reserved-word renaming).
 *
 * Upstream: zenwave-sdk `templating/CustomHandlebarsHelpers`, `templating/AsyncapiHandlebarsHelpers`,
 * `templating/VisitedHelper`, `utils/NamingUtils`.
 */
public class AsyncApiHelpers @JvmOverloads constructor(
    private val models: ModelinaConfig? = null,
) : HelperLibrary {
    override fun register(handlebars: Handlebars, semantics: AsyncApiSemantics) {
        handlebars.registerHelpers(Library(semantics, models).helpers)
    }

    override val helperNames: Set<String> get() = NAMES

    public companion object {
        /**
         * Every helper name [register] installs. A script helper (G.012) using one of these names clashes with the
         * built-in library.
         */
        @JvmStatic
        public val NAMES: Set<String> = linkedSetOf(
            "pascalCase", "instanceName", "uncapitalize", "kebabCase", "snakeCase", "dotPath",
            "jsonPath",
            "concat", "path", "eq", "neq", "startsWith", "endsWith", "contains",
            "ifTruthy", "not", "or", "and", "isTruthy", "isFalsy", "size", "indent", "assign", "joinWithTemplate",
            "import", "imports",
            "modelName", "typeName", "schemaId", "sampleOf",
            "operationMessages", "replyMessages", "operationReply", "replyChannel", "channelMessages",
            "operationChannel", "operationService", "roleTypeOf", "operationIdOf", "channelIdOf",
            "messageNameOf", "matchingServices",
            "initVisited", "isVisited",
        ) + MarkdownHelpers.NAMES
    }
}

private class Library(
    private val semantics: AsyncApiSemantics,
    private val models: ModelinaConfig?,
) {
    private val typeNames = ModelTypeNames(semantics.document, models)
    private val visited = LinkedHashMap<String, IdentityList>()
    private val imports = RootImports()

    val helpers: Map<String, Helper> = buildMap()

    private fun buildMap(): Map<String, Helper> {
        val out = LinkedHashMap<String, Helper>()
        fun add(name: String, helper: Helper) {
            out[name] = helper
        }
        add("pascalCase") { _, o -> textArg(o.params.firstOrNull())?.let(::serviceTypeName) }
        add("instanceName") { _, o -> textArg(o.params.firstOrNull())?.let(::instanceName) }
        add("uncapitalize") { _, o -> textArg(o.params.firstOrNull())?.let(::uncapitalize) }
        add("kebabCase") { _, o -> textArg(o.params.firstOrNull())?.let(::kebabCase) }
        add("snakeCase") { _, o -> textArg(o.params.firstOrNull())?.let(::snakeCase) }
        add("dotPath") { _, o -> textArg(o.params.firstOrNull())?.let(::dotPath) }
        add("jsonPath") { _, o -> jsonPath(o) }
        add("concat") { _, o -> o.params.joinToString("") { renderText(it) } }
        add("path") { _, o -> o.params.joinToString("/") { renderText(it) }.replace(SLASHES, "/") }
        add("eq") { _, o -> eq(o.params.getOrNull(0), o.params.getOrNull(1)) }
        add("neq") { _, o -> !eq(o.params.getOrNull(0), o.params.getOrNull(1)) }
        add("startsWith") { _, o -> textArg(o.params.getOrNull(0))?.startsWith(textArg(o.params.getOrNull(1)) ?: return@add false) ?: false }
        add("endsWith") { _, o -> textArg(o.params.getOrNull(0))?.endsWith(textArg(o.params.getOrNull(1)) ?: return@add false) ?: false }
        add("contains") { _, o -> contains(o) }
        add("ifTruthy") { _, o -> if (isHelperTruthy(o.params.getOrNull(0))) o.params.getOrNull(1) ?: "" else o.params.getOrNull(2) ?: "" }
        add("not") { _, o -> helperNot(o.params.firstOrNull()) }
        add("or") { _, o -> o.params.any { isHelperTruthy(it) } }
        add("and") { _, o -> o.params.isNotEmpty() && o.params.all { isHelperTruthy(it) } }
        add("isTruthy") { _, o -> isHelperTruthy(o.params.firstOrNull()) }
        add("isFalsy") { _, o -> !isHelperTruthy(o.params.firstOrNull()) }
        add("size") { _, o -> sizeOf(o.params.firstOrNull()) }
        add("indent") { _, o -> indent(renderText(o.params.firstOrNull()), intHash(o, "spaces", 0)) }
        add("assign") { ctx, o -> assign(ctx, o) }
        add("joinWithTemplate") { _, o -> joinWithTemplate(o) }
        add("import") { ctx, o -> recordImport(ctx, o) }
        add("imports") { ctx, o -> emitImports(ctx, o) }
        add("modelName") { _, o -> typeNames.resolve(schemaArg(o.params.firstOrNull()))?.modelName }
        add("typeName") { _, o -> typeNames.resolve(schemaArg(o.params.firstOrNull()))?.typeName }
        add("sampleOf") { _, o -> sampleOf(o) }
        add("schemaId") { _, o -> schemaArg(o.params.firstOrNull())?.let(::schemaIdOf) }
        add("operationMessages") { _, o -> operation(o.params.firstOrNull())?.let { semantics.operationMessages(it) }.orEmpty() }
        add("replyMessages") { _, o -> operation(o.params.firstOrNull())?.let { semantics.replyMessages(it) }.orEmpty() }
        add("operationReply") { _, o -> operation(o.params.firstOrNull())?.let { semantics.reply(it) } }
        add("replyChannel") { _, o -> operation(o.params.firstOrNull())?.let { semantics.replyChannel(it) } }
        add("channelMessages") { _, o -> channel(o.params.firstOrNull())?.let { semantics.channelMessages(it) }.orEmpty() }
        add("operationChannel") { _, o -> operation(o.params.firstOrNull())?.let { semantics.channel(it) } }
        add("operationService") { _, o -> operation(o.params.firstOrNull())?.let { semantics.serviceName(it) } }
        add("roleTypeOf") { ctx, o -> roleTypeName(ctx, o) }
        add("operationIdOf") { _, o -> operation(o.params.firstOrNull())?.let { semantics.operationId(it) } }
        add("channelIdOf") { _, o -> channel(o.params.firstOrNull())?.let { semantics.channelId(it) } }
        add("messageNameOf") { _, o -> asNode(o.params.firstOrNull())?.let(::messageNameOf) }
        add("matchingServices") { ctx, o -> matchingServices(ctx, o) }
        add("initVisited") { _, o -> textArg(o.params.firstOrNull())?.let { visited[it] = IdentityList() }; null }
        add("isVisited") { _, o -> isVisited(o) }
        out.putAll(MarkdownHelpers(semantics.document).helpers)
        check(out.keys == AsyncApiHelpers.NAMES) {
            "helper names: extra ${out.keys - AsyncApiHelpers.NAMES}, missing ${AsyncApiHelpers.NAMES - out.keys}"
        }
        return out
    }

    private fun MutableMap<String, Helper>.add(name: String, block: Helper) {
        put(name, block)
    }

    /** openapi-sampler on the schema (a message unwraps to its payload); `$ref`s resolve in the document. */
    private fun sampleOf(options: HelperOptions): Any? {
        val schema = schemaArg(options.params.firstOrNull()) ?: return null
        val sampling = SamplerOptions(
            skipNonRequired = hashFlag(options, "skipNonRequired"),
            skipReadOnly = hashFlag(options, "skipReadOnly"),
            skipWriteOnly = hashFlag(options, "skipWriteOnly"),
            maxSampleDepth = intHash(options, "maxSampleDepth", SamplerOptions().maxSampleDepth),
        )
        return try {
            OpenApiSampler.sample(schema, sampling, semantics.document)
        } catch (e: IllegalArgumentException) {
            null // unresolvable $ref
        }
    }

    private fun jsonPath(options: HelperOptions): Any? {
        val source = options.params.getOrNull(0)
        val path = options.params.drop(1).joinToString("") { renderText(it) }
        return if (options.hash.containsKey("default")) JSONPath.get(source, path, options.hash["default"]) else JSONPath.get<Any?>(source, path)
    }

    private fun contains(options: HelperOptions): Boolean {
        val text = textArg(options.params.getOrNull(0)) ?: return false
        val part = textArg(options.params.getOrNull(1)) ?: return false
        return if (hashFlag(options, "ignoreCase")) text.contains(part, ignoreCase = true) else text.contains(part)
    }

    private fun assign(context: Any?, options: HelperOptions): Any? {
        val name = textArg(options.params.getOrNull(0)) ?: return null
        val root = rootMap(context, options) ?: return null
        val fn = options.fn
        if (fn != null) {
            root[name] = fn.apply(context, BlockOptions(options.data, null)).trim()
        } else if (options.params.size > 1 && options.params[1] != null) {
            root[name] = options.params[1]
        }
        return null
    }

    private fun joinWithTemplate(options: HelperOptions): String {
        val fn = options.fn ?: return ""
        val pairs = entriesOf(options.params.getOrNull(0))
        val chosen = if (hashFlag(options, "removeDuplicates")) distinct(pairs) else pairs
        val delimiter = (options.hash["delimiter"] as? String) ?: "\n"
        val frame = if (options.data != null) DataFrame.create(options.data) else null
        return chosen.mapIndexed { index, (key, value) ->
            if (frame != null) {
                frame["key"] = key ?: index
                frame["index"] = index
                frame["first"] = index == 0
                frame["last"] = index == chosen.lastIndex
                frame["value"] = value
            }
            fn.apply(value, BlockOptions(frame, listOf(value, key ?: index)))
        }.joinToString(delimiter)
    }

    private fun recordImport(context: Any?, options: HelperOptions): Any? {
        val root = rootMap(context, options) ?: return null
        val bag = imports.bag(root)
        for (param in options.params) {
            val line = renderText(param).trim()
            if (line.isNotEmpty() && line !in bag) bag += line
        }
        return null
    }

    private fun emitImports(context: Any?, options: HelperOptions): String {
        val fn = options.fn
        if (fn != null) return uniqueLines(fn.apply(context, BlockOptions(options.data, null)))
        val root = rootMap(context, options) ?: return ""
        return imports.bag(root).joinToString("\n")
    }

    private fun roleTypeName(context: Any?, options: HelperOptions): String? {
        val op = operation(options.params.getOrNull(0)) ?: return null
        return semantics.roleType(op, roleOf(context, options, 1))?.name
    }

    private fun matchingServices(context: Any?, options: HelperOptions): List<Map<String, Any?>> {
        val root = rootMap(context, options)
        val role = roleOf(context, options, 0)
        val filters = OperationFilters(
            operationIds = stringList(root?.get("operationIds")),
            excludeOperationIds = stringList(root?.get("excludeOperationIds")),
            bindingTypes = stringList(root?.get("bindingTypes")),
        )
        return semantics.services(role, filters).map { service ->
            linkedMapOf<String, Any?>(
                "serviceName" to service.name,
                "operationRoleType" to service.roleType.name,
                "serviceSuffix" to service.roleType.serviceSuffix,
                "isProducer" to service.isProducer,
                "operations" to service.operations,
                "serviceOperationIds" to service.operations.map { semantics.operationId(it) },
            )
        }
    }

    private fun roleOf(context: Any?, options: HelperOptions, param: Int): AsyncApiRole {
        val named = textArg(options.params.getOrNull(param))
            ?: rootMap(context, options)?.get(TemplateSetManifest.OPTION_ROLE)?.toString()
        return AsyncApiRole.fromValue(named) ?: AsyncApiRole.PROVIDER
    }

    private fun isVisited(options: HelperOptions): Boolean {
        val key = textArg(options.params.getOrNull(0)) ?: return false
        val value = options.params.getOrNull(1)
        val register = hashFlag(options, "register")
        val list = visited[key] ?: if (register) IdentityList().also { visited[key] = it } else return false
        val seen = list.contains(value)
        if (register && !seen) list.add(value)
        return seen
    }

    private fun operation(value: Any?): Map<String, Any?>? = when (value) {
        is String -> semantics.operation(value)
        else -> asNode(value)
    }

    private fun channel(value: Any?): Map<String, Any?>? = when (value) {
        is String -> asNode(asNode(semantics.document["channels"])?.get(value))
            ?: asNode(asNode(asNode(semantics.document["components"])?.get("channels"))?.get(value))
        else -> asNode(value)
    }
}

private fun eq(a: Any?, b: Any?): Boolean = when {
    a is Map<*, *> || a is List<*> || b is Map<*, *> || b is List<*> -> a === b
    else -> eqText(a) == eqText(b)
}

private fun sizeOf(value: Any?): Int = when (value) {
    is List<*> -> value.size
    is Map<*, *> -> value.size
    is String -> value.length
    else -> 0
}

/** Java `String.lines`: a trailing line break does not add an empty line. */
private fun indent(text: String, spaces: Int): String {
    val pad = " ".repeat(spaces.coerceAtLeast(0))
    val lines = text.lines()
    val body = if (lines.size > 1 && lines.last().isEmpty()) lines.dropLast(1) else lines
    return body.joinToString("\n") { pad + it }
}

private fun entriesOf(value: Any?): List<Pair<Any?, Any?>> = when (value) {
    is List<*> -> value.map { null to it }
    is Map<*, *> -> value.entries.map { it.key to it.value }
    else -> emptyList()
}

private fun distinct(items: List<Pair<Any?, Any?>>): List<Pair<Any?, Any?>> {
    val out = mutableListOf<Pair<Any?, Any?>>()
    for (item in items) if (out.none { sameValue(it.second, item.second) }) out += item
    return out
}

private fun uniqueLines(text: String): String {
    val out = mutableListOf<String>()
    for (line in text.lines()) {
        val trimmed = line.trim()
        if (trimmed.isNotEmpty() && trimmed !in out) out += trimmed
    }
    return out.joinToString("\n")
}

/** A message (has `payload`, no schema keywords) unwraps to its payload. Anything else is the schema as given. */
private fun schemaArg(value: Any?): Map<String, Any?>? {
    val map = asNode(value) ?: return null
    val payload = map["payload"]
    val message = payload is Map<*, *> &&
        map["\$id"] == null && map["x-parser-schema-id"] == null &&
        map["type"] == null && map["properties"] == null
    return if (message) asNode(payload) else map
}

private fun schemaIdOf(schema: Map<String, Any?>): String? =
    nonEmptyString(schema["\$id"])
        ?: nonEmptyString(schema["x-parser-schema-id"])
        ?: asNode(schema["schema"])?.let { nonEmptyString(it["\$id"]) ?: nonEmptyString(it["x-parser-schema-id"]) }

private fun messageNameOf(message: Map<String, Any?>): String? =
    nonEmptyString(message["name"]) ?: nonEmptyString(message["x-parser-message-name"])

/** Import lines recorded against a render's root context, matched by identity. */
private class RootImports {
    private val roots = mutableListOf<Any>()
    private val bags = mutableListOf<MutableList<String>>()

    fun bag(root: Any): MutableList<String> {
        val index = roots.indexOfFirst { it === root }
        if (index >= 0) return bags[index]
        val bag = mutableListOf<String>()
        roots += root
        bags += bag
        return bag
    }
}

private val SLASHES = Regex("/+")
