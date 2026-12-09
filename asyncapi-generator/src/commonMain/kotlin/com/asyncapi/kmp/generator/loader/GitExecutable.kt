package com.asyncapi.kmp.generator.loader

/**
 * Absolute path of `git` on [path] (the `PATH` value), `null` when absent. Never the working directory: relative and
 * empty entries are skipped (Windows `CreateProcess`/libuv search the cwd first, so a planted `git.exe` would run).
 * Windows: `;`-separated, quotes stripped, tried with each [pathExt] extension. Same rule as the CLI's `findExecutable`.
 */
internal fun findGit(path: String?, pathExt: String?, windows: Boolean, isFile: (String) -> Boolean): String? {
    val candidates = if (windows) {
        (pathExt?.takeIf { it.isNotBlank() } ?: ".COM;.EXE;.BAT;.CMD")
            .split(';').map { it.trim() }.filter { it.startsWith(".") }.map { "git" + it.lowercase() }
    } else {
        listOf("git")
    }
    for (raw in path.orEmpty().split(if (windows) ';' else ':')) {
        val dir = raw.trim().removeSurrounding("\"")
        val absolute = if (windows) {
            (dir.length >= 3 && dir[0].isLetter() && dir[1] == ':' && (dir[2] == '\\' || dir[2] == '/')) || dir.startsWith("\\\\")
        } else {
            dir.startsWith("/")
        }
        if (!absolute) continue
        val base = dir.trimEnd('/', '\\')
        for (candidate in candidates) {
            val full = base + (if (windows) "\\" else "/") + candidate
            if (isFile(full)) return full
        }
    }
    return null
}

/** `git clone` arguments: shallow, no hooks/fsmonitor, `--` before the (validated) URL and directory. */
internal fun gitCloneArgs(url: String, ref: String?, dir: String): List<String> = buildList {
    addAll(listOf("-c", "core.hooksPath=/dev/null", "-c", "core.fsmonitor=false", "-c", "protocol.allow=never", "-c", "protocol.https.allow=always"))
    addAll(listOf("clone", "--depth", "1", "--quiet"))
    if (ref != null) addAll(listOf("--branch", ref))
    add("--")
    add(url)
    add(dir)
}
