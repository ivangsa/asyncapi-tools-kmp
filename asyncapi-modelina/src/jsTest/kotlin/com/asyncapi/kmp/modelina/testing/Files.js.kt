package com.asyncapi.kmp.modelina.testing

@JsModule("node:fs")
private external object NodeFs {
    fun readFileSync(path: String, encoding: String): String
    fun existsSync(path: String): Boolean
    fun readdirSync(path: String): Array<String>
}

internal actual fun readTextFile(path: String): String = NodeFs.readFileSync(path, "utf8")

internal actual fun fileExists(path: String): Boolean = NodeFs.existsSync(path)

internal actual fun listFiles(path: String): List<String> =
    if (NodeFs.existsSync(path)) NodeFs.readdirSync(path).sorted() else emptyList()
