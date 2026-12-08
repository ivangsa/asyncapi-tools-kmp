package com.asyncapi.kmp.parser.validation

internal actual suspend fun <T> completing(block: suspend () -> T): T = block()
