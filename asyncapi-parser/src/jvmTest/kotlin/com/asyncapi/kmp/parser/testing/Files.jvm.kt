package com.asyncapi.kmp.parser.testing

import java.io.File

internal actual fun readTextFile(path: String): String = File(path).readText(Charsets.UTF_8)
