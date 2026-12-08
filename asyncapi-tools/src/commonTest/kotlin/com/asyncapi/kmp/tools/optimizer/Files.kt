package com.asyncapi.kmp.tools.optimizer

/** Reads a UTF-8 text file by absolute path (JVM: java.io, JS: node:fs). */
internal expect fun readTextFile(path: String): String

/** File names in directory [path] (absolute), sorted. */
internal expect fun listFiles(path: String): List<String>
