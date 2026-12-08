package com.asyncapi.kmp.tools.optimizer

import kotlin.jvm.JvmOverloads

/**
 * Stable library-owned error codes. Callers map them to process exit codes; this module never exits.
 *
 * Upstream: packages/optimizer/src/errors.ts (`OptimizerErrorCode`)
 */
public enum class OptimizerErrorCode(public val id: String) {
    INPUT_INVALID("OPTIMIZER_INPUT_INVALID"),
    DOCUMENT_PARSE_FAILED("OPTIMIZER_DOCUMENT_PARSE_FAILED"),
    REPORT_NOT_GENERATED("OPTIMIZER_REPORT_NOT_GENERATED"),
    SERIALIZATION_FAILED("OPTIMIZER_SERIALIZATION_FAILED"),
}

/**
 * Base error thrown by the optimizer.
 *
 * Upstream: packages/optimizer/src/errors.ts (`OptimizerError`)
 */
public open class OptimizerError @JvmOverloads constructor(
    public val code: OptimizerErrorCode,
    message: String,
    public val details: Any? = null,
    cause: Throwable? = null,
) : Exception(message, cause)

/** Input was neither an object nor a YAML/JSON string. Code: `OPTIMIZER_INPUT_INVALID`. */
public class OptimizerInputError @JvmOverloads constructor(
    code: OptimizerErrorCode,
    message: String,
    details: Any? = null,
    cause: Throwable? = null,
) : OptimizerError(code, message, details, cause)

/** Parser could not produce a document. Code: `OPTIMIZER_DOCUMENT_PARSE_FAILED`. */
public class OptimizerParseError @JvmOverloads constructor(
    code: OptimizerErrorCode,
    message: String,
    details: Any? = null,
    cause: Throwable? = null,
) : OptimizerError(code, message, details, cause)

/** [Optimizer.getOptimizedDocument] before [Optimizer.getReport]. Code: `OPTIMIZER_REPORT_NOT_GENERATED`. */
public class OptimizerStateError @JvmOverloads constructor(
    code: OptimizerErrorCode,
    message: String,
    details: Any? = null,
    cause: Throwable? = null,
) : OptimizerError(code, message, details, cause)

/** Optimized document could not be serialized. Code: `OPTIMIZER_SERIALIZATION_FAILED`. */
public class OptimizerSerializationError @JvmOverloads constructor(
    code: OptimizerErrorCode,
    message: String,
    details: Any? = null,
    cause: Throwable? = null,
) : OptimizerError(code, message, details, cause)
