package com.asyncapi.kmp.generator.markdown

import com.asyncapi.kmp.generator.sampler.Undefined
import com.asyncapi.kmp.handlebars.Helper
import com.asyncapi.kmp.handlebars.HelperOptions

/**
 * `md*` helpers of the built-in `markdown` set (G.010), registered with [com.asyncapi.kmp.generator.AsyncApiHelpers]
 * on every run, so other documentation sets can reuse them. Each renders one markdown-template 2.0.0 component (or
 * answers one question its JSX asks) for a node of the resolved AsyncAPI 3 document. Reference:
 * `docs/template-helpers.md` ("Markdown").
 */
internal class MarkdownHelpers(private val document: Map<String, Any?>) {
    val helpers: Map<String, Helper> = linkedMapOf(
        "mdSchema" to Helper { _, o -> MarkdownComponents.schema(o.params.firstOrNull(), o.hash["name"] as? String, flag(o, "hideTitle")) },
        "mdBindings" to Helper { _, o -> MarkdownComponents.bindings(o.params.getOrNull(0), text(o, 1)) },
        "mdExtensions" to Helper { _, o -> MarkdownComponents.extensions(o.params.getOrNull(0), text(o, 1)) },
        "mdTags" to Helper { _, o -> MarkdownComponents.tags(o.params.getOrNull(0), text(o, 1)) },
        "mdServerVariables" to Helper { _, o -> MarkdownComponents.serverVariables(o.params.firstOrNull()) },
        "mdServerUrl" to Helper { _, o -> MarkdownComponents.serverUrl(o.params.firstOrNull()) },
        "mdSecurity" to Helper { _, o ->
            MarkdownComponents.security(o.hash["protocol"] as? String, o.params.firstOrNull(), (o.hash["header"] as? String) ?: "Security")
        },
        "mdParameters" to Helper { _, o -> MarkdownComponents.parameters(o.params.firstOrNull()) },
        "mdOperationType" to Helper { _, o ->
            val type = MarkdownComponents.operationType(o.params.firstOrNull())
            if (flag(o, "upper")) type.uppercase() else type
        },
        "mdOperationMessages" to Helper { _, o -> MarkdownComponents.operationMessages(o.params.firstOrNull()) },
        "mdReplyMessages" to Helper { _, o -> MarkdownComponents.replyMessages(o.params.firstOrNull()) },
        "mdMessagesIntro" to Helper { _, o -> messagesIntro(o) },
        "mdChannelOperations" to Helper { _, o -> MarkdownComponents.channelOperations(document, o.params.firstOrNull()) },
        "mdServerLinks" to Helper { _, o -> MarkdownComponents.operationServerLinks(document, o.params.firstOrNull()) },
        "mdExamples" to Helper { _, o -> MarkdownComponents.examples(o.params.getOrNull(0), text(o, 1)) },
        "mdFrontMatter" to Helper { _, o -> frontMatter(o) },
        "mdSlug" to Helper { _, o -> Md.slugify(o.params.firstOrNull() as? String ?: "") },
        "mdText" to Helper { _, o -> jsText(o) },
        "mdTrim" to Helper { _, o -> (o.params.firstOrNull() as? String)?.trim() },
        "mdContentType" to Helper { _, o ->
            val message = o.params.firstOrNull() as? Map<*, *>
            (message?.get("contentType") as? String)?.takeIf { it.isNotEmpty() } ?: document["defaultContentType"] as? String
        },
    )

    private fun flag(o: HelperOptions, name: String): Boolean = o.hash[name] == true || o.hash[name] == "true"

    private fun text(o: HelperOptions, index: Int): String = o.params.getOrNull(index) as? String ?: ""

    /**
     * `mdText node key`: the property as a JS template literal shows it (`null` → `null`, absent → `undefined`);
     * `mdText value`: the value.
     */
    private fun jsText(o: HelperOptions): String {
        if (o.params.size >= 2) {
            val node = o.params[0] as? Map<*, *> ?: return "undefined"
            val key = o.params[1] as? String ?: return "undefined"
            return JsText.string(if (node.containsKey(key)) node[key] else Undefined)
        }
        return JsText.string(o.params.firstOrNull())
    }

    /**
     * Intro line (`Text` with 2 line breaks) before the messages when there is more than one: `mdMessagesIntro operation`
     * (operation messages) or `mdMessagesIntro operation reply=true` (reply messages).
     */
    private fun messagesIntro(o: HelperOptions): String {
        val operation = o.params.firstOrNull()
        val type = MarkdownComponents.operationType(operation)
        if (flag(o, "reply")) {
            if (MarkdownComponents.replyMessages(operation).size <= 1) return ""
            val text = when (type) {
                "request" -> "Receive **one of** the following messages as a response to the request:"
                "reply" -> "Replying with **one of** the following messages:"
                else -> ""
            }
            return Md.text(text, newLines = 2)
        }
        if (MarkdownComponents.operationMessages(operation).size <= 1) return ""
        val text = when (type) {
            "send" -> "Sending **one of** the following messages:"
            "request" -> "Request contains **one of** the following messages:"
            "receive" -> "Receive **one of** the following messages:"
            "reply" -> "Request contains **one of** the following messages:"
            else -> "Accepts **one of** the following messages:"
        }
        return Md.text(text, newLines = 2)
    }

    /** `mdFrontMatter content info version`: the front matter block; [content] = the parsed `frontMatter` file. */
    private fun frontMatter(o: HelperOptions): String {
        val content = o.params.getOrNull(0)
        require(content !is String) {
            "frontMatter: expected the parsed content of the front matter file (the CLI reads it), got a path: '$content'"
        }
        val info = o.params.getOrNull(1) as? Map<*, *>
        val title = JsText.string(info?.get("title") ?: Undefined)
        val version = (o.params.getOrNull(2) as? String)?.takeIf { it.isNotEmpty() } ?: JsText.string(info?.get("version") ?: Undefined)
        return MarkdownComponents.frontMatter(content, title, version)
    }

    companion object {
        val NAMES: List<String> = listOf(
            "mdSchema", "mdBindings", "mdExtensions", "mdTags", "mdServerVariables", "mdServerUrl", "mdSecurity",
            "mdParameters", "mdOperationType", "mdOperationMessages", "mdReplyMessages", "mdMessagesIntro",
            "mdChannelOperations", "mdServerLinks", "mdExamples", "mdFrontMatter", "mdSlug", "mdText", "mdTrim",
            "mdContentType",
        )
    }
}
