package com.asyncapi.kmp.cli.errors

import com.asyncapi.kmp.engine.errors.ApplicationError
import com.asyncapi.kmp.engine.errors.CliErrorCode
import com.asyncapi.kmp.tools.diff.DiffOverrideInvalidError
import com.asyncapi.kmp.tools.diff.DiffVersionMismatchError
import com.asyncapi.kmp.tools.optimizer.OptimizerError
import com.asyncapi.kmp.tools.optimizer.OptimizerErrorCode
import com.github.ajalt.clikt.core.Abort
import com.github.ajalt.clikt.core.BadParameterValue
import com.github.ajalt.clikt.core.IncorrectArgumentValueCount
import com.github.ajalt.clikt.core.IncorrectOptionValueCount
import com.github.ajalt.clikt.core.MissingArgument
import com.github.ajalt.clikt.core.MissingOption
import com.github.ajalt.clikt.core.MultiUsageError
import com.github.ajalt.clikt.core.MutuallyExclusiveGroupException
import com.github.ajalt.clikt.core.NoSuchArgument
import com.github.ajalt.clikt.core.NoSuchOption
import com.github.ajalt.clikt.core.NoSuchSubcommand
import com.github.ajalt.clikt.core.UsageError
import com.github.ajalt.clikt.output.Localization
import com.github.ajalt.clikt.output.ParameterFormatter

/**
 * Maps any failure to an [ApplicationError] (upstream `mapError`).
 *
 * Upstream classifies untyped JS errors by `code` and message regexes; here clikt usage errors are typed,
 * and library exceptions are mapped by the task that wires the library in (C.003 I/O, C.006 Modelina, ...).
 * Unknown failures → [CliErrorCode.INTERNAL_ERROR].
 *
 * Upstream: src/apps/cli/internal/output/error-mapper.ts
 */
internal object ErrorMapper {
    private val defaultLocalization = object : Localization {}

    fun map(error: Throwable): ApplicationError = when (error) {
        is ApplicationError -> error
        is UsageError -> mapUsage(error)
        // clikt raises Abort when a prompt is interrupted (Ctrl+C / EOF).
        is Abort -> ApplicationError(CliErrorCode.INTERRUPTED, "The command was interrupted.", cause = error)
        is OptimizerError -> mapOptimizer(error)
        // QUIRK Q340 (fixed): upstream rethrows TypeError for version mismatch (`err.name` = TypeError)
        is DiffVersionMismatchError -> ApplicationError(
            CliErrorCode.DIFF_VERSION_MISMATCH, error.message ?: "diff between different AsyncAPI version is not allowed",
            displayName = "DiffVersionMismatchError", cause = error,
        )
        is DiffOverrideInvalidError -> ApplicationError(
            CliErrorCode.DIFF_OVERRIDE_INVALID, error.message ?: "Override data must be an object",
            displayName = "DiffOverrideInvalidError", cause = error,
        )
        else -> ApplicationError(
            CliErrorCode.INTERNAL_ERROR,
            error.message ?: "An unknown error occurred",
            displayName = "Error",
            cause = error,
        )
    }

    private fun mapOptimizer(error: OptimizerError): ApplicationError {
        val code = when (error.code) {
            OptimizerErrorCode.INPUT_INVALID -> CliErrorCode.DOCUMENT_SYNTAX_INVALID
            OptimizerErrorCode.DOCUMENT_PARSE_FAILED -> CliErrorCode.DOCUMENT_PARSE_FAILED
            OptimizerErrorCode.SERIALIZATION_FAILED -> CliErrorCode.FILE_SERIALIZATION_FAILED
            OptimizerErrorCode.REPORT_NOT_GENERATED -> CliErrorCode.INTERNAL_STATE_ERROR
        }
        return ApplicationError(
            code,
            error.message ?: "The optimizer failed.",
            displayName = error::class.simpleName ?: "OptimizerError",
            cause = error,
        )
    }

    /** Usage error message without the help formatter's styling. */
    fun usageMessage(error: UsageError): String {
        val first = (error as? MultiUsageError)?.errors?.first() ?: error
        val localization = first.context?.localization ?: error.context?.localization ?: defaultLocalization
        return first.formatMessage(localization, ParameterFormatter.Plain)
    }

    private fun mapUsage(error: UsageError): ApplicationError {
        val first = (error as? MultiUsageError)?.errors?.first() ?: error
        val code = when (first) {
            is NoSuchSubcommand -> CliErrorCode.COMMAND_NOT_FOUND
            // upstream (oclif): `asyncapi --foo` is looked up as a command id → command_not_found hook
            is NoSuchOption -> if (first.context?.parent == null) CliErrorCode.COMMAND_NOT_FOUND else CliErrorCode.CLI_FLAG_INVALID
            is NoSuchArgument -> CliErrorCode.CLI_FLAG_INVALID
            is MissingArgument, is MissingOption, is IncorrectArgumentValueCount -> CliErrorCode.CLI_ARGUMENT_REQUIRED
            is MutuallyExclusiveGroupException -> CliErrorCode.CLI_OPTIONS_CONFLICT
            is BadParameterValue, is IncorrectOptionValueCount -> CliErrorCode.CLI_FLAG_VALUE_INVALID
            else -> CliErrorCode.CLI_FLAG_INVALID
        }
        return ApplicationError(code, usageMessage(error), displayName = "Error", cause = error)
    }
}
