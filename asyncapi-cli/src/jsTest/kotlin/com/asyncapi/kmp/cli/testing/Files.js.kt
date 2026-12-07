package com.asyncapi.kmp.cli.testing

@JsModule("node:fs")
private external object NodeFs {
    fun readFileSync(path: String, encoding: String): String
}

internal actual fun readTextFile(path: String): String = NodeFs.readFileSync(path, "utf8")
