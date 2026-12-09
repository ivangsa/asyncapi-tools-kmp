package com.asyncapi.kmp.generator.markdown

import com.asyncapi.kmp.generator.sampler.OpenApiSampler
import com.asyncapi.kmp.generator.sampler.Undefined

/**
 * Components of the built-in `markdown` set that need more than template logic (recursion, JS text rules). Each
 * returns the exact text the React component renders; the set's templates compose them (`docs/template-helpers.md`,
 * "Markdown"). Arguments are map-contract nodes of a resolved AsyncAPI 3 document.
 *
 * Upstream: markdown-template 2.0.0 `components/{Bindings,Extensions,Message,Operations,Security,Servers,Tags,
 * FrontMatter}.js`, `helpers/{common,message,server}.js`.
 */
internal object MarkdownComponents {
    private fun node(value: Any?): Map<*, *>? = value as? Map<*, *>

    private fun str(value: Any?): String? = value as? String

    private fun nonEmpty(value: Any?): String? = (value as? String)?.takeIf { it.isNotEmpty() }

    /** `<Schema schema hideTitle/>` for a message `payload`/`headers` (or any schema node). */
    fun schema(json: Any?, name: String?, hideTitle: Boolean): String =
        if (json == null) "" else SchemaTable.render(MdSchema(json, null, multiFormat = true), name, hideTitle)

    /** `<Bindings name item/>`: one schema table per binding of [item]. */
    fun bindings(item: Any?, name: String): String {
        val bindings = node(node(item)?.get("bindings")) ?: return ""
        val sb = StringBuilder()
        for ((protocol, binding) in bindings) {
            val schemaName = "${Md.inlineCode(protocol)} $name"
            sb.append(SchemaTable.render(SchemaTable.jsonToSchema(binding), schemaName, hideTitle = false))
        }
        return sb.toString()
    }

    /** `<Extensions name item/>`: the custom `x-` keys of [item] as a schema table. */
    fun extensions(item: Any?, name: String): String {
        val extensions = SchemaTable.customExtensions(extensionsOf(item))
        if (extensions.isEmpty()) return ""
        return SchemaTable.render(SchemaTable.jsonToSchema(extensions), name, hideTitle = false)
    }

    /** `<Tags name item/>`. */
    fun tags(item: Any?, name: String): String {
        val tags = (node(item)?.get("tags") as? List<*>)?.map { node(it) } ?: return ""
        if (tags.isEmpty()) return ""
        val rows = tags.map { tag ->
            val docs = externalDocsOf(tag)
            val docsText = docs?.let {
                val label = nonEmpty(it["description"]) ?: "Find more info here"
                "[$label](${JsText.string(it["url"] ?: Undefined)})"
            }
            listOf(str(tag?.get("name")).orEmpty(), nonEmpty(tag?.get("description")) ?: "-", docsText ?: "-")
        }
        return Md.text(Md.header(5, name) + Md.table(listOf("Name", "Description", "Documentation"), rows))
    }

    /** `ServerVariables`: the URL variables table of a server. */
    fun serverVariables(server: Any?): String {
        val variables = node(node(server)?.get("variables")) ?: return ""
        if (variables.isEmpty()) return ""
        val rows = variables.map { (id, v) ->
            val variable = node(v)
            val default = variable?.get("default")
            val allowed = variable?.get("enum")
            listOf(
                JsText.string(id).ifEmpty { "-" },
                nonEmpty(variable?.get("description")) ?: "-",
                if (JsText.truthy(default)) Md.inlineCode(default) else "_None_",
                if (JsText.truthy(allowed)) (allowed as? List<*>).orEmpty().joinToString(", ") { Md.inlineCode(it) } else "_Any_",
            )
        }
        return Md.text(Md.header(4, "URL Variables") + Md.table(listOf("Name", "Description", "Default value", "Allowed values"), rows))
    }

    /** `Server.url()` of parser-js v3: `protocol://host/pathname`. */
    fun serverUrl(server: Any?): String {
        val s = node(server) ?: return ""
        var host = JsText.string(s["host"] ?: Undefined)
        if (!host.endsWith("/")) host = "$host/"
        var pathname = nonEmpty(s["pathname"]).orEmpty()
        if (pathname.startsWith("/")) pathname = pathname.substring(1)
        return "${JsText.string(s["protocol"] ?: Undefined)}://$host$pathname"
    }

    /** `OperationParameters`: channel parameters as a schema table under `#### Parameters`. */
    fun parameters(channel: Any?): String {
        val parameters = node(node(channel)?.get("parameters")) ?: return ""
        if (parameters.isEmpty()) return ""
        val properties = LinkedHashMap<String, Any?>()
        for ((id, p) in parameters) {
            val parameter = node(p)
            val schema = LinkedHashMap<String, Any?>()
            schema["type"] = "string"
            for (key in listOf("description", "enum", "default", "examples")) {
                if (parameter?.containsKey(key) == true) schema[key] = parameter[key]
            }
            val description = parameter?.get("description")
            if (JsText.truthy(description)) schema["description"] = description
            if (parameter?.containsKey("location") == true) schema[SchemaTable.EXT_PARAMETER_LOCATION] = parameter["location"]
            properties[JsText.string(id)] = schema
        }
        val json = linkedMapOf(
            "type" to "object",
            "properties" to properties,
            "required" to parameters.keys.map { JsText.string(it) },
            SchemaTable.EXT_RENDER_TYPE to false,
            SchemaTable.EXT_RENDER_ADDITIONAL_INFO to false,
        )
        return Md.text(Md.header(4, "Parameters") + SchemaTable.render(MdSchema(json, null, multiFormat = false), null, hideTitle = true))
    }

    // ---- operations (helpers/common.js) ----

    /** `CommonHelpers.getOperationType` for 3.x: `request`, `send`, `reply` or `receive`. */
    fun operationType(operation: Any?): String {
        val op = node(operation) ?: return "receive"
        val hasReply = op["reply"] != null
        return when {
            op["action"] == "send" -> if (hasReply) "request" else "send"
            op["action"] == "receive" && hasReply -> "reply"
            else -> "receive"
        }
    }

    /** Messages of an operation with their parser-js `id()`: channel message key, or `x-parser-unique-object-id`. */
    fun operationMessages(operation: Any?): List<Map<String, Any?>> {
        val op = node(operation) ?: return emptyList()
        val messages = op["messages"]
        if (messages is List<*>) return messages.mapNotNull { node(it) }.map { entry(it, it["x-parser-unique-object-id"]) }
        return channelMessages(op["channel"])
    }

    private fun channelMessages(channel: Any?): List<Map<String, Any?>> =
        node(node(channel)?.get("messages"))?.mapNotNull { (k, v) -> node(v)?.let { entry(it, k) } }.orEmpty()

    /** Reply messages: `reply.messages`, else (also when empty) the reply channel's messages. */
    fun replyMessages(operation: Any?): List<Map<String, Any?>> {
        val reply = node(node(operation)?.get("reply")) ?: return emptyList()
        val own = reply["messages"]
        val list = when (own) {
            is List<*> -> own.mapNotNull { node(it) }
            is Map<*, *> -> own.values.mapNotNull { node(it) }
            else -> emptyList()
        }
        if (list.isNotEmpty()) return list.map { entry(it, it["x-parser-unique-object-id"]) }
        return channelMessages(reply["channel"])
    }

    private fun entry(message: Map<*, *>, id: Any?): Map<String, Any?> = linkedMapOf(
        "message" to message,
        "messageId" to (id as? String),
        "headerName" to messageHeader(message, id as? String),
    )

    private fun messageHeader(message: Map<*, *>, id: String?): String {
        var header = "Message"
        nonEmpty(message["title"])?.let { header += " $it" }
        (nonEmpty(message["name"]) ?: id?.takeIf { it.isNotEmpty() })?.let { header += " `$it`" }
        return header
    }

    /** Operations of [channel] (operations whose channel has the same `x-parser-unique-object-id`), in document order. */
    fun channelOperations(document: Any?, channel: Any?): List<Map<String, Any?>> {
        val channelId = node(channel)?.get("x-parser-unique-object-id")
        val operations = node(node(document)?.get("operations")) ?: return emptyList()
        return operations.mapNotNull { (id, op) ->
            val operation = node(op) ?: return@mapNotNull null
            if (node(operation["channel"])?.get("x-parser-unique-object-id") != channelId) return@mapNotNull null
            linkedMapOf("operation" to operation, "operationId" to JsText.string(id))
        }
    }

    /** Servers the operation is limited to (`[id](#slug-server)` links), empty when its channel is on all servers. */
    fun operationServerLinks(document: Any?, channel: Any?): String {
        val all = node(node(document)?.get("servers")).orEmpty()
        val allowed = node(channel)?.get("servers") as? List<*>
        val servers = all.entries.filter { (_, s) -> allowed.isNullOrEmpty() || allowed.any { it === s } }
        if (servers.size == all.size) return ""
        return servers.joinToString(", ") { (id, _) -> "[${JsText.string(id)}](#${Md.slugify(JsText.string(id))}-server)" }
    }

    // ---- security (components/Security.js, helpers/server.js) ----

    private const val KAFKA = "kafka"
    private const val KAFKA_SECURE = "kafka-secure"

    private fun isKafka(protocol: String?) = protocol == KAFKA || protocol == KAFKA_SECURE

    /** `<Security protocol security header/>`; [security] = the `security` list of a server or operation. */
    fun security(protocol: String?, security: Any?, header: String): String {
        val requirements = (security as? List<*>).orEmpty()
        val rendered = when {
            requirements.isNotEmpty() -> requirements.mapIndexed { i, r -> requirementItem(protocol, node(r), true, i) }.joinToString("")
            isKafka(protocol) -> requirementItem(protocol, null, false, 0)
            else -> return ""
        }
        return Md.text(Md.header(4, header) + Md.text(rendered))
    }

    private fun requirementItem(protocol: String?, scheme: Map<*, *>?, hasRequirement: Boolean, index: Int): String {
        val items = if (!hasRequirement) {
            securityItem(protocol, null, emptyList())
        } else {
            val scopes = (scheme?.get("scopes") as? List<*>).orEmpty().map { JsText.string(it) }
            securityItem(protocol, scheme, scopes)
        }
        return Md.text(Md.header(5, "Security Requirement ${index + 1}") + Md.text(items))
    }

    private fun securityItem(protocol: String?, scheme: Map<*, *>?, requiredScopes: List<String>): String {
        val schemas = StringBuilder()
        if (scheme != null) {
            nonEmpty(scheme["name"])?.let { schemas.append(Md.listItem("Name: $it")) }
            nonEmpty(scheme["in"])?.let { schemas.append(Md.listItem("In: $it")) }
            nonEmpty(scheme["scheme"])?.let { schemas.append(Md.listItem("Scheme: $it")) }
            nonEmpty(scheme["bearerFormat"])?.let { schemas.append(Md.listItem("Bearer format: $it")) }
            nonEmpty(scheme["openIdConnectUrl"])?.let { schemas.append(Md.listItem("OpenID Connect URL: ${Md.link(it, it)}")) }
        }
        if (isKafka(protocol)) {
            val (securityProtocol, saslMechanism) = kafkaSecurity(protocol, scheme)
            securityProtocol?.let { schemas.append(Md.listItem("security.protocol: $it")) }
            saslMechanism?.let { schemas.append(Md.listItem("sasl.mechanism: $it")) }
        }
        node(scheme?.get("flows"))?.let { flows -> schemas.append(flowsItem(flows, requiredScopes)) }

        val type = nonEmpty(scheme?.get("type"))?.let { securityType(it) }
        val sb = StringBuilder()
        type?.let { sb.append(Md.listItem("Type: `$it`")) }
        if (schemas.isNotEmpty()) sb.append(Md.text(schemas.toString(), indent = 2))
        nonEmpty(scheme?.get("description"))?.let { sb.append(Md.text(it, indent = 2)) }
        return Md.text(sb.toString())
    }

    private val FLOW_HEADERS = listOf("Flow", "Auth URL", "Token URL", "Refresh URL", "Scopes")

    private fun flowsItem(flows: Map<*, *>, requiredScopes: List<String>): String {
        val rows = listOf("authorizationCode", "clientCredentials", "implicit", "password").map { name ->
            val flow = node(flows[name])
            fun url(key: String) = nonEmpty(flow?.get(key))?.let { "[$it]($it)" } ?: "-"
            val scopes = node(flow?.get("availableScopes"))
            listOf(
                flowName(name),
                url("authorizationUrl"),
                url("tokenUrl"),
                url("refreshUrl"),
                if (scopes.isNullOrEmpty()) "-" else scopes.keys.joinToString(", ") { "`${JsText.string(it)}`" },
            )
        }
        val sb = StringBuilder("Flows:")
        sb.append("\n\n")
        if (requiredScopes.isNotEmpty()) {
            sb.append(Md.text("Required scopes: ${requiredScopes.joinToString(", ") { "`$it`" }}", newLines = 2, indent = 2))
        }
        sb.append(Md.text(Md.table(FLOW_HEADERS, rows), indent = 2))
        return Md.listItem(sb.toString())
    }

    /** `ServerHelpers.securityType`. */
    private fun securityType(value: String): String = when (value) {
        "apiKey" -> "API key"
        "oauth2" -> "OAuth2"
        "openIdConnect" -> "Open ID"
        "http" -> "HTTP"
        "userPassword" -> "User/Password"
        "X509" -> "X509"
        "symmetricEncryption" -> "Symmetric Encription"
        "asymmetricEncryption" -> "Asymmetric Encription"
        "httpApiKey" -> "HTTP API key"
        "scramSha256" -> "ScramSha256"
        "scramSha512" -> "ScramSha512"
        "gssapi" -> "GSSAPI"
        "plain" -> "PLAIN"
        else -> "API key"
    }

    /** `ServerHelpers.flowName`. */
    private fun flowName(value: String): String = when (value) {
        "implicit" -> "Implicit"
        "password" -> "Password"
        "clientCredentials" -> "Client credentials"
        "authorizationCode" -> "Authorization Code"
        else -> "Implicit"
    }

    /** `ServerHelpers.getKafkaSecurity`: `security.protocol` and `sasl.mechanism`. */
    private fun kafkaSecurity(protocol: String?, scheme: Map<*, *>?): Pair<String?, String?> {
        var securityProtocol = if (protocol == KAFKA) {
            if (scheme != null) "SASL_PLAINTEXT" else "PLAINTEXT"
        } else {
            if (scheme != null) "SASL_SSL" else "SSL"
        }
        var saslMechanism: String? = null
        if (scheme != null) {
            when (scheme["type"]) {
                "plain" -> saslMechanism = "PLAIN"
                "scramSha256" -> saslMechanism = "SCRAM-SHA-256"
                "scramSha512" -> saslMechanism = "SCRAM-SHA-512"
                "oauth2" -> saslMechanism = "OAUTHBEARER"
                "gssapi" -> saslMechanism = "GSSAPI"
                "X509" -> securityProtocol = "SSL"
            }
        }
        return securityProtocol to saslMechanism
    }

    // ---- message examples (components/Message.js, helpers/message.js) ----

    /** `<Examples type message/>`: given examples, else one generated by `sampleOf` (openapi-sampler). */
    fun examples(message: Any?, type: String): String {
        val msg = node(message) ?: return ""
        val headers = type == "headers"
        val label = if (headers) "headers" else "payload"
        val given = givenExamples(msg, label)
        if (given != null) return Md.blockQuote("Examples of $label") + examplesList(given)
        val schema = msg[label] ?: return ""
        if (!JsText.truthy(schema)) return ""
        return Md.blockQuote("Examples of $label _(generated)_") + Md.text(Md.codeBlock(generateExample(schema)), newLines = 2)
    }

    /** `MessageHelpers.getPayloadExamples` / `getHeadersExamples`. */
    private fun givenExamples(message: Map<*, *>, key: String): List<Triple<Any?, Any?, Any?>>? {
        val examples = (message["examples"] as? List<*>).orEmpty().map { node(it) }
        if (examples.any { JsText.truthy(it?.get(key)) }) {
            val list = examples.filter { JsText.truthy(it?.get(key)) }.map { Triple(it?.get("name"), it?.get("summary"), it?.get(key)) }
            if (list.isNotEmpty()) return list
        }
        val schema = MdSchema(message[key] ?: return null, null, multiFormat = true)
        if (!JsText.truthy(message[key])) return null
        val schemaExamples = schema.examples()
        if (!JsText.truthy(schemaExamples) || schemaExamples === Undefined) return null
        return (schemaExamples as? List<*>)?.map { Triple(null, null, it) }
    }

    private fun examplesList(examples: List<Triple<Any?, Any?, Any?>>): String = examples.joinToString("") { (name, summary, example) ->
        val sb = StringBuilder()
        if (JsText.truthy(name)) sb.append(Md.text("_${JsText.string(name)}_", newLines = 2))
        if (JsText.truthy(summary)) sb.append(Md.text(JsText.string(summary), newLines = 2))
        sb.append(Md.codeBlock(JsText.jsonPretty(example)))
        Md.text(sb.toString(), newLines = 2)
    }

    /** `MessageHelpers.generateExample`. */
    private fun generateExample(schema: Any?): String {
        val sample = try {
            OpenApiSampler.sample(schema)
        } catch (e: IllegalArgumentException) {
            null
        }
        // QUIRK Q376 (fixed): upstream `sample(...) || ''` printed `""` for falsy samples (`0`, `false`, `""`).
        return JsText.jsonPretty(sample ?: "")
    }

    // ---- front matter (components/FrontMatter.js) ----

    /**
     * `<FrontMatter/>`: [content] (the parsed front matter file) as YAML between `---` lines, `{{title}}` and
     * `{{version}}` replaced.
     */
    fun frontMatter(content: Any?, title: String, version: String): String {
        val yaml = YamlText.stringify(content).split("{{title}}").joinToString(title).split("{{version}}").joinToString(version)
        return Md.text("---\n$yaml---", newLines = 2)
    }
}
