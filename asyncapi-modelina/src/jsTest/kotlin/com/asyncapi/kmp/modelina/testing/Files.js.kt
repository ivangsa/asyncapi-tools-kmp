package com.asyncapi.kmp.modelina.testing

@JsModule("node:fs")
private external object NodeFs {
    fun readFileSync(path: String, encoding: String): String
    fun existsSync(path: String): Boolean
}

internal actual fun readTextFile(path: String): String = NodeFs.readFileSync(path, "utf8")

internal actual fun fileExists(path: String): Boolean = NodeFs.existsSync(path)
