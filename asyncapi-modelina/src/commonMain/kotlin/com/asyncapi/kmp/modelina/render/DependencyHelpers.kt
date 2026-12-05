package com.asyncapi.kmp.modelina.render

import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel

// Port of `helpers/DependencyHelpers.ts`.

/**
 * Function to make it easier to render JS/TS dependencies based on module system
 *
 * @param moduleSystem `"CJS"` | `"ESM"`
 */
internal fun renderJavaScriptDependency(
    toImport: String,
    fromModule: String,
    moduleSystem: String,
): String = if (moduleSystem == "CJS") {
    "const $toImport = require('$fromModule');"
} else {
    "import $toImport from '$fromModule';"
}

/**
 * Function to make an array of ConstrainedMetaModels only contain unique values (ignores different in memory instances)
 *
 * @param array to make unique
 */
internal fun makeUnique(array: List<ConstrainedMetaModel>): MutableList<ConstrainedMetaModel> {
    val seen = HashSet<String>()
    return array.filterTo(ArrayList()) { item ->
        val naiveIdentifier = item.name + item.type
        seen.add(naiveIdentifier)
    }
}
