package com.asyncapi.kmp.modelina.generators.java

import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedReferenceModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedUnionModel
import com.asyncapi.kmp.modelina.render.AbstractDependencyManager
import kotlin.jvm.JvmOverloads

/** Upstream: src/generators/java/JavaDependencyManager.ts */
public class JavaDependencyManager @JvmOverloads constructor(
    public val options: JavaOptions,
    dependencies: MutableList<String> = mutableListOf(),
) : AbstractDependencyManager(dependencies) {
    private val modelDependencies = mutableListOf<ConstrainedMetaModel>()

    public fun renderImport(model: ConstrainedMetaModel, packageName: String): String = "import $packageName.${model.name};"

    /** Imports of the models added with [addModelDependency] and of the nearest dependencies of [model]. */
    public fun renderAllModelDependencies(model: ConstrainedMetaModel, packageName: String): String =
        (modelDependencies + model.getNearestDependencies())
            .filter { dependencyModel ->
                when {
                    dependencyModel is ConstrainedUnionModel -> !unionIncludesBuiltInTypes(dependencyModel)
                    dependencyModel is ConstrainedReferenceModel && dependencyModel.ref is ConstrainedUnionModel ->
                        !unionIncludesBuiltInTypes(dependencyModel.ref as ConstrainedUnionModel)
                    else -> true
                }
            }
            .joinToString("\n") { renderImport(it, packageName) }

    public fun addModelDependency(model: ConstrainedMetaModel) {
        modelDependencies.add(model)
    }
}
