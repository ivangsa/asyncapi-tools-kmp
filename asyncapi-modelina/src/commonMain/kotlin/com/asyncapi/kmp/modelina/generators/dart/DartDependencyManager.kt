package com.asyncapi.kmp.modelina.generators.dart

import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.render.AbstractDependencyManager
import com.asyncapi.kmp.modelina.util.FormatHelpers
import kotlin.jvm.JvmOverloads

/** Upstream: src/generators/dart/DartDependencyManager.ts */
public class DartDependencyManager @JvmOverloads constructor(
    public val options: DartOptions,
    dependencies: MutableList<String> = mutableListOf(),
) : AbstractDependencyManager(dependencies) {
    /** Import of a model from its file in [packageName]. */
    public fun renderImport(model: ConstrainedMetaModel, packageName: String): String =
        "import 'package:$packageName/${FormatHelpers.snakeCase(model.name)}.dart';"

    /** Imports of the models [model] references directly, one per line. */
    public fun renderAllModelDependencies(model: ConstrainedMetaModel, packageName: String): String =
        model.getNearestDependencies().joinToString("\n") { renderImport(it, packageName) }
}
