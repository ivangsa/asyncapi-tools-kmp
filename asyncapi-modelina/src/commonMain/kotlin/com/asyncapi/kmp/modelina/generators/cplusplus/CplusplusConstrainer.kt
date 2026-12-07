@file:JvmName("CplusplusConstrainers")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.cplusplus

import com.asyncapi.kmp.modelina.constrain.ConstantConstraint
import com.asyncapi.kmp.modelina.constrain.Constraints
import com.asyncapi.kmp.modelina.constrain.TypeContext
import com.asyncapi.kmp.modelina.constrain.TypeMapping
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

// Upstream: src/generators/cplusplus/CplusplusConstrainer.ts, src/generators/cplusplus/constrainer/ConstantConstrainer.ts

/** [type] as `std::optional<type>` (adding `#include <optional>`) for a property that is not required. */
private fun ensureOptional(context: TypeContext<ConstrainedMetaModel, *, CplusplusDependencyManager>, type: String): String {
    val property = context.partOfProperty
    if (property != null && !property.required) {
        context.dependencyManager.addDependency("#include <optional>")
        return "std::optional<$type>"
    }
    return type
}

/** [type] after adding [include] to the dependencies, see [ensureOptional]. */
private fun withInclude(
    context: TypeContext<ConstrainedMetaModel, *, CplusplusDependencyManager>,
    include: String,
    type: String,
): String {
    context.dependencyManager.addDependency(include)
    return ensureOptional(context, type)
}

/** `<namespace>::<model name>`: objects, references and enums are rendered as their own models. */
private fun namespaced(context: TypeContext<ConstrainedMetaModel, CplusplusOptions, CplusplusDependencyManager>): String =
    ensureOptional(context, "${context.options.namespace}::${context.constrainedModel.name}")

public val CplusplusDefaultTypeMapping: CplusplusTypeMapping = TypeMapping(
    Object = ::namespaced,
    Reference = ::namespaced,
    Any = { withInclude(it, "#include <any>", "std::any") },
    Float = { ensureOptional(it, "double") },
    Integer = { ensureOptional(it, "int") },
    String = { withInclude(it, "#include <string>", "std::string") },
    Boolean = { ensureOptional(it, "bool") },
    Tuple = { withInclude(it, "#include <tuple>", "std::tuple<${it.constrainedModel.tuple.joinToString(", ") { value -> value.value.type }}>") },
    Array = { withInclude(it, "#include <vector>", "std::vector<${it.constrainedModel.valueModel.type}>") },
    //Returning name here because all enum models have been split out
    Enum = ::namespaced,
    Union = { withInclude(it, "#include <variant>", "std::variant<${it.constrainedModel.union.joinToString(", ") { model -> model.type }}>") },
    Dictionary = {
        withInclude(it, "#include <map>", "std::map<${it.constrainedModel.key.type}, ${it.constrainedModel.value.type}>")
    },
)

/** Default C++ constant constraint: C++ renders no constants (`null`). */
public fun cplusplusConstantConstraint(): ConstantConstraint<CplusplusOptions> = { null }

public val CplusplusDefaultConstraints: CplusplusConstraints = Constraints(
    enumKey = cplusplusEnumKeyConstraint(),
    enumValue = cplusplusEnumValueConstraint(),
    modelName = cplusplusModelNameConstraint(),
    propertyKey = cplusplusPropertyKeyConstraint(),
    constant = cplusplusConstantConstraint(),
)
