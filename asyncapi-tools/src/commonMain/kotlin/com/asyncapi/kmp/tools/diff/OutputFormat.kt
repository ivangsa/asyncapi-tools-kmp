package com.asyncapi.kmp.tools.diff

/**
 * `json`, `yaml`/`yml`, or `markdown`/`md`.
 *
 * Upstream: packages/diff/src/types.ts (`OutputType`)
 */
public enum class DiffOutputFormat {
    JSON,
    YAML,
    MARKDOWN,
    ;

    public companion object {
        /** `json`, `yaml`, `yml`, `markdown`, or `md`. */
        public fun fromWire(value: String): DiffOutputFormat? = when (value) {
            "json" -> JSON
            "yaml", "yml" -> YAML
            "markdown", "md" -> MARKDOWN
            else -> null
        }
    }
}

/**
 * How object values are shown inside a Markdown dropdown. `yml` is YAML with a `yml` fence.
 *
 * Upstream: packages/diff/src/types.ts (`MarkdownSubtype`)
 */
public enum class MarkdownSubtype(public val wire: String) {
    JSON("json"),
    YAML("yaml"),
    YML("yml"),
    ;

    public companion object {
        public fun fromWire(value: String): MarkdownSubtype? = when (value) {
            "json" -> JSON
            "yaml" -> YAML
            "yml" -> YML
            else -> null
        }
    }
}
