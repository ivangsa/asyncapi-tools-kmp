package com.asyncapi.kmp.modelina.testing

import java.io.File

internal actual fun readTextFile(path: String): String = File(path).readText(Charsets.UTF_8)

internal actual fun fileExists(path: String): Boolean = File(path).exists()
