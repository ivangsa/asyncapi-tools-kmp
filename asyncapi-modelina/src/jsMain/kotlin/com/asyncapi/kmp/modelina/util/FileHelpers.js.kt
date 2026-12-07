package com.asyncapi.kmp.modelina.util

@JsModule("node:fs")
private external object NodeFs {
    fun mkdirSync(path: String, options: dynamic): String?
    fun writeFileSync(path: String, data: String, encoding: String)
}

@JsModule("node:path")
private external object NodePath {
    fun resolve(vararg paths: String): String
    fun dirname(path: String): String
}

internal actual fun writeToFileSystem(directory: String, relativePath: String, content: String) {
    val file = NodePath.resolve(directory, relativePath)
    val options: dynamic = js("({})")
    options.recursive = true
    NodeFs.mkdirSync(NodePath.dirname(file), options)
    NodeFs.writeFileSync(file, content, "utf8")
}
