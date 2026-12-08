package com.asyncapi.kmp.cli.testing

@JsModule("node:fs")
private external object NodeFs {
    fun readFileSync(path: String, encoding: String): String
    fun mkdtempSync(prefix: String): String
    fun realpathSync(path: String): String
    fun rmSync(path: String, options: dynamic)
    fun readdirSync(path: String): Array<String>
    fun statSync(path: String): dynamic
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

internal actual fun createTempDirectory(): String =
    NodeFs.realpathSync(NodeFs.mkdtempSync(NodePath.join(NodeOs.tmpdir(), "asyncapi-cli-")))

internal actual fun deleteRecursively(path: String) {
    NodeFs.rmSync(path, js("({recursive: true, force: true})"))
}

internal actual fun isDirectoryPath(path: String): Boolean = NodeFs.statSync(path).isDirectory() as Boolean

internal actual fun listDirectory(path: String): List<String> =
    if (isDirectoryPath(path)) NodeFs.readdirSync(path).sorted() else emptyList()
