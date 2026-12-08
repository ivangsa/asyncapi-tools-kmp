package com.asyncapi.kmp.tools.testing

internal expect fun readTextFile(path: String): String

internal expect fun listFiles(path: String): List<String>
