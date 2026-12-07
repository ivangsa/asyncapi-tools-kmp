package com.asyncapi.kmp.cli

/** Process output; platform mains write to stdout/stderr, tests capture. */
internal interface CliIo {
    fun out(text: String)
    fun err(text: String)
}
