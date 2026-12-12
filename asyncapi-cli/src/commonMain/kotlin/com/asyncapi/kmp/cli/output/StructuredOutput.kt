package com.asyncapi.kmp.cli.output

import com.asyncapi.kmp.engine.output.JsonText
import com.asyncapi.kmp.engine.errors.ApplicationError

/** `--json` envelope status (upstream `StructuredStatus`). */
internal enum class StructuredStatus(val text: String) { SUCCESS("success"), WARNING("warning"), ERROR("error") }

/**
 * The `--json` envelope `{status, message, data, errors[{code, message}]}` (D24), same key order as upstream.
 * [data] holds plain values (maps, lists, strings, numbers, booleans, null).
 *
 * Upstream: src/apps/cli/internal/output/types.ts, base.ts (`toSuccessJson`, `toErrorJson`)
 */
internal class StructuredOutput(
    val status: StructuredStatus,
    val message: String,
    val data: Map<String, Any?>?,
    val errors: List<StructuredError> = emptyList(),
) {
    fun toPlain(): Map<String, Any?> = linkedMapOf(
        "status" to status.text,
        "message" to message,
        "data" to data,
        "errors" to errors.map { linkedMapOf("code" to it.code, "message" to it.message) },
    )

    /**
     * Upstream renders command results and errors with oclif `logJson` (`JSON.stringify(v, null, 2)`) and the
     * command-not-found hook / streamed events compact (`JSON.stringify(v)`); both end with a newline.
     */
    fun render(pretty: Boolean = true): String = JsonText.stringify(toPlain(), if (pretty) "  " else "") + "\n"

    companion object {
        fun success(message: String, data: Map<String, Any?>, status: StructuredStatus = StructuredStatus.SUCCESS) =
            StructuredOutput(status, message, data)

        fun error(error: ApplicationError) = StructuredOutput(
            StructuredStatus.ERROR,
            error.message,
            error.details,
            listOf(StructuredError(error.code.name, error.message)),
        )
    }
}

internal class StructuredError(val code: String, val message: String)
