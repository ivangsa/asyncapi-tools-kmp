package com.asyncapi.kmp.modelina.constrain

import com.asyncapi.kmp.modelina.metamodel.ConstrainedAnyModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedArrayModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedBooleanModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedDictionaryModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedFloatModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedIntegerModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectPropertyModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedReferenceModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedStringModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedTupleModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedUnionModel
import com.asyncapi.kmp.modelina.render.AbstractDependencyManager
import kotlin.jvm.JvmOverloads

// Port of `helpers/TypeHelpers.ts`.
// `dependencyManager` is nullable: upstream specs omit it (`{ constrainedModel, options }`).

public class TypeContext<out T : ConstrainedMetaModel, Options, DependencyManager : AbstractDependencyManager?> @JvmOverloads constructor(
    /**
     * If the model is a property in an object model this can be used to conditionally change types based on property information.
     */
    public val partOfProperty: ConstrainedObjectPropertyModel? = null,
    /**
     * The underlying options provided to the generator
     */
    public val options: Options,
    /**
     * The specific constrained model that we are trying to find the type for
     */
    public val constrainedModel: T,
    /**
     * Dependency manager that can be used to add custom dependencies to the rendering of the model, such as when using external types.
     */
    public val dependencyManager: DependencyManager,
)

public typealias TypeMappingFunction<T, Options, DependencyManager> =
    (context: TypeContext<T, Options, DependencyManager>) -> String

/** TS object type used as a literal (spread/overridden): Kotlin class with [copy]. Property names as upstream. */
@Suppress("PropertyName")
public open class TypeMapping<Options, DependencyManager : AbstractDependencyManager?>(
    public val Object: TypeMappingFunction<ConstrainedObjectModel, Options, DependencyManager>,
    public val Reference: TypeMappingFunction<ConstrainedReferenceModel, Options, DependencyManager>,
    public val Any: TypeMappingFunction<ConstrainedAnyModel, Options, DependencyManager>,
    public val Float: TypeMappingFunction<ConstrainedFloatModel, Options, DependencyManager>,
    public val Integer: TypeMappingFunction<ConstrainedIntegerModel, Options, DependencyManager>,
    public val String: TypeMappingFunction<ConstrainedStringModel, Options, DependencyManager>,
    public val Boolean: TypeMappingFunction<ConstrainedBooleanModel, Options, DependencyManager>,
    public val Tuple: TypeMappingFunction<ConstrainedTupleModel, Options, DependencyManager>,
    public val Array: TypeMappingFunction<ConstrainedArrayModel, Options, DependencyManager>,
    public val Enum: TypeMappingFunction<ConstrainedEnumModel, Options, DependencyManager>,
    public val Union: TypeMappingFunction<ConstrainedUnionModel, Options, DependencyManager>,
    public val Dictionary: TypeMappingFunction<ConstrainedDictionaryModel, Options, DependencyManager>,
) {
    /** `{ ...typeMapping, x }`. */
    @Suppress("LocalVariableName")
    @JvmOverloads
    public fun copy(
        Object: TypeMappingFunction<ConstrainedObjectModel, Options, DependencyManager> = this.Object,
        Reference: TypeMappingFunction<ConstrainedReferenceModel, Options, DependencyManager> = this.Reference,
        Any: TypeMappingFunction<ConstrainedAnyModel, Options, DependencyManager> = this.Any,
        Float: TypeMappingFunction<ConstrainedFloatModel, Options, DependencyManager> = this.Float,
        Integer: TypeMappingFunction<ConstrainedIntegerModel, Options, DependencyManager> = this.Integer,
        String: TypeMappingFunction<ConstrainedStringModel, Options, DependencyManager> = this.String,
        Boolean: TypeMappingFunction<ConstrainedBooleanModel, Options, DependencyManager> = this.Boolean,
        Tuple: TypeMappingFunction<ConstrainedTupleModel, Options, DependencyManager> = this.Tuple,
        Array: TypeMappingFunction<ConstrainedArrayModel, Options, DependencyManager> = this.Array,
        Enum: TypeMappingFunction<ConstrainedEnumModel, Options, DependencyManager> = this.Enum,
        Union: TypeMappingFunction<ConstrainedUnionModel, Options, DependencyManager> = this.Union,
        Dictionary: TypeMappingFunction<ConstrainedDictionaryModel, Options, DependencyManager> = this.Dictionary,
    ): TypeMapping<Options, DependencyManager> = TypeMapping(
        Object, Reference, Any, Float, Integer, String, Boolean, Tuple, Array, Enum, Union, Dictionary,
    )

    /** Java: a [Builder] pre-filled with this mapping (e.g. a language's defaults), to override some types. */
    public fun toBuilder(): Builder<Options, DependencyManager> = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use [copy] with named arguments). Start from [toBuilder]. */
    @Suppress("FunctionName", "LocalVariableName")
    public class Builder<Options, DependencyManager : AbstractDependencyManager?> internal constructor(
        private var built: TypeMapping<Options, DependencyManager>,
    ) {
        public fun Object(Object: TypeMappingFunction<ConstrainedObjectModel, Options, DependencyManager>): Builder<Options, DependencyManager> =
            apply { built = built.copy(Object = Object) }
        public fun Reference(Reference: TypeMappingFunction<ConstrainedReferenceModel, Options, DependencyManager>): Builder<Options, DependencyManager> =
            apply { built = built.copy(Reference = Reference) }
        public fun Any(Any: TypeMappingFunction<ConstrainedAnyModel, Options, DependencyManager>): Builder<Options, DependencyManager> =
            apply { built = built.copy(Any = Any) }
        public fun Float(Float: TypeMappingFunction<ConstrainedFloatModel, Options, DependencyManager>): Builder<Options, DependencyManager> =
            apply { built = built.copy(Float = Float) }
        public fun Integer(Integer: TypeMappingFunction<ConstrainedIntegerModel, Options, DependencyManager>): Builder<Options, DependencyManager> =
            apply { built = built.copy(Integer = Integer) }
        public fun String(String: TypeMappingFunction<ConstrainedStringModel, Options, DependencyManager>): Builder<Options, DependencyManager> =
            apply { built = built.copy(String = String) }
        public fun Boolean(Boolean: TypeMappingFunction<ConstrainedBooleanModel, Options, DependencyManager>): Builder<Options, DependencyManager> =
            apply { built = built.copy(Boolean = Boolean) }
        public fun Tuple(Tuple: TypeMappingFunction<ConstrainedTupleModel, Options, DependencyManager>): Builder<Options, DependencyManager> =
            apply { built = built.copy(Tuple = Tuple) }
        public fun Array(Array: TypeMappingFunction<ConstrainedArrayModel, Options, DependencyManager>): Builder<Options, DependencyManager> =
            apply { built = built.copy(Array = Array) }
        public fun Enum(Enum: TypeMappingFunction<ConstrainedEnumModel, Options, DependencyManager>): Builder<Options, DependencyManager> =
            apply { built = built.copy(Enum = Enum) }
        public fun Union(Union: TypeMappingFunction<ConstrainedUnionModel, Options, DependencyManager>): Builder<Options, DependencyManager> =
            apply { built = built.copy(Union = Union) }
        public fun Dictionary(Dictionary: TypeMappingFunction<ConstrainedDictionaryModel, Options, DependencyManager>): Builder<Options, DependencyManager> =
            apply { built = built.copy(Dictionary = Dictionary) }
        public fun build(): TypeMapping<Options, DependencyManager> = built
    }
}

/** `{ ...context, constrainedModel }`. */
private fun <N : ConstrainedMetaModel, Options, DependencyManager : AbstractDependencyManager?> TypeContext<*, Options, DependencyManager>.with(
    constrainedModel: N,
): TypeContext<N, Options, DependencyManager> = TypeContext(partOfProperty, options, constrainedModel, dependencyManager)

/** Upstream passes `context` itself (same object) for the simple types: unchecked cast, same instance. */
@Suppress("UNCHECKED_CAST")
private fun <N : ConstrainedMetaModel, Options, DependencyManager : AbstractDependencyManager?> TypeContext<*, Options, DependencyManager>.self(): TypeContext<N, Options, DependencyManager> =
    this as TypeContext<N, Options, DependencyManager>

internal fun <T : ConstrainedMetaModel, Options, DependencyManager : AbstractDependencyManager?> getTypeFromMapping(
    typeMapping: TypeMapping<Options, DependencyManager>,
    context: TypeContext<T, Options, DependencyManager>,
): String {
    return when (val constrainedModel = context.constrainedModel) {
        is ConstrainedObjectModel -> typeMapping.Object(context.with(constrainedModel))
        is ConstrainedReferenceModel -> typeMapping.Reference(context.with(constrainedModel))
        is ConstrainedAnyModel -> typeMapping.Any(context.self())
        is ConstrainedFloatModel -> typeMapping.Float(context.self())
        is ConstrainedIntegerModel -> typeMapping.Integer(context.self())
        is ConstrainedStringModel -> typeMapping.String(context.self())
        is ConstrainedBooleanModel -> typeMapping.Boolean(context.self())
        is ConstrainedTupleModel -> typeMapping.Tuple(context.with(constrainedModel))
        is ConstrainedArrayModel -> typeMapping.Array(context.with(constrainedModel))
        is ConstrainedEnumModel -> typeMapping.Enum(context.with(constrainedModel))
        is ConstrainedUnionModel -> typeMapping.Union(context.with(constrainedModel))
        is ConstrainedDictionaryModel -> typeMapping.Dictionary(context.with(constrainedModel))
    }
}
