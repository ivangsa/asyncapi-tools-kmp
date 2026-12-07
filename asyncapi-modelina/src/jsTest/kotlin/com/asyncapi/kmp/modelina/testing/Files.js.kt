package com.asyncapi.kmp.modelina.testing

@JsModule("node:fs")
private external object NodeFs {
    fun readFileSync(path: String, encoding: String): String
    fun existsSync(path: String): Boolean
    fun readdirSync(path: String): Array<String>
    fun mkdtempSync(prefix: String): String
    fun rmSync(path: String, options: dynamic)
}

@JsModule("node:os")
private external object NodeOs {
    fun tmpdir(): String
}

@JsModule("node:path")
private external object NodePath {
    fun join(vararg paths: String): String
}

internal actual fun readTextFile(path: String): String = NodeFs.readFileSync(path, "utf8")

internal actual fun fileExists(path: String): Boolean = NodeFs.existsSync(path)

internal actual fun listFiles(path: String): List<String> =
    if (NodeFs.existsSync(path)) NodeFs.readdirSync(path).sorted() else emptyList()

internal actual fun createTempDirectory(prefix: String): String = NodeFs.mkdtempSync(NodePath.join(NodeOs.tmpdir(), prefix))

internal actual fun deleteRecursively(path: String) {
    val options: dynamic = js("({})")
    options.recursive = true
    options.force = true
    NodeFs.rmSync(path, options)
}
