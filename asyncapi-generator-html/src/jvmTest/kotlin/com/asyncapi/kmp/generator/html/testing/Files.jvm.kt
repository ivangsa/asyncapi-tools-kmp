package com.asyncapi.kmp.generator.html.testing

import java.io.File

internal actual fun readTextFile(path: String): String = File(path).readText(Charsets.UTF_8)
