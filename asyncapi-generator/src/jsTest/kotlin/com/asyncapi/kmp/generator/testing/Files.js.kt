package com.asyncapi.kmp.generator.testing

@JsModule("node:fs")
private external object NodeFs {
    fun readFileSync(path: String, encoding: String): String
    fun readdirSync(path: String): Array<String>
}

internal actual fun readTextFile(path: String): String = NodeFs.readFileSync(path, "utf8")

internal actual fun listFiles(path: String): List<String> = NodeFs.readdirSync(path).sorted()
