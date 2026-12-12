package com.asyncapi.kmp.engine

/** Engine internals shared with `asyncapi-cli` (D43); not a stable API. */
@RequiresOptIn(message = "asyncapi-engine internal API, used by asyncapi-cli only", level = RequiresOptIn.Level.ERROR)
@Retention(AnnotationRetention.BINARY)
@Target(
    AnnotationTarget.CLASS, AnnotationTarget.FUNCTION, AnnotationTarget.PROPERTY, AnnotationTarget.TYPEALIAS,
    AnnotationTarget.CONSTRUCTOR,
)
public annotation class InternalEngineApi
