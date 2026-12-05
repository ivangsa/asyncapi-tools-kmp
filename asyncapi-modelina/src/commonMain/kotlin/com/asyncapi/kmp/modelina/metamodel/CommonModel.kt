package com.asyncapi.kmp.modelina.metamodel

import com.asyncapi.kmp.modelina.jscompat.jsIncludes
import com.asyncapi.kmp.modelina.jscompat.jsOr
import com.asyncapi.kmp.modelina.jscompat.jsSameValueZero
import com.asyncapi.kmp.modelina.jscompat.jsStrictEquals
import com.asyncapi.kmp.modelina.jscompat.jsTruthy
import com.asyncapi.kmp.modelina.jscompat.jsUnique
import com.asyncapi.kmp.modelina.util.IdentityMap
import com.asyncapi.kmp.modelina.util.Logger
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

public data class MergingOptions(
    /**
     * When models are merged, should merging models constrict the `merging to` model?
     * If false, `required` keyword would no longer be applied from the `merging from` model.
     */
    val constrictModels: Boolean? = null,
)

public val defaultMergingOptions: MergingOptions = MergingOptions(constrictModels = true)

/**
 * Common internal representation for a model.
 *
 * JS class instance with arbitrary own properties: [props] holds them in insertion order (like
 * `Object.entries`). Absent key = JS `undefined`; key with `null` = JS `null`. Typed accessors are views
 * over [props] (unchecked, like TS types); setting `null` through them removes the key.
 * Graph node: may be shared/cyclic, identity semantics only (no equals/hashCode/toString, rule 7).
 */
public class CommonModel {
    /** Own enumerable properties, insertion-ordered. */
    public val props: MutableMap<String, Any?> = LinkedHashMap()

    public operator fun get(name: String): Any? = props[name]
    public operator fun set(name: String, value: Any?) {
        props[name] = value
    }
    public fun has(name: String): Boolean = props.containsKey(name)

    public var extend: MutableList<CommonModel>? by prop("extend")
    public var originalInput: Any? by prop("originalInput")
    public var `$id`: String? by prop("\$id")
    /** `string | string[]` */
    public var type: Any? by prop("type")
    public var enum: MutableList<Any?>? by prop("enum")
    public var const: Any? by prop("const")
    public var discriminator: String? by prop("discriminator")
    /** `CommonModel | CommonModel[]` */
    public var items: Any? by prop("items")
    public var properties: MutableMap<String, CommonModel>? by prop("properties")
    public var additionalProperties: CommonModel? by prop("additionalProperties")
    public var patternProperties: MutableMap<String, CommonModel>? by prop("patternProperties")
    public var required: MutableList<String>? by prop("required")
    public var additionalItems: CommonModel? by prop("additionalItems")
    public var union: MutableList<CommonModel>? by prop("union")
    public var format: String? by prop("format")

    /**
     * Retrieves data from originalInput by given key
     *
     * @param key given key
     * @returns {any}
     */
    public fun getFromOriginalInput(key: String): Any? {
        val input = jsOr(this.originalInput) { LinkedHashMap<String, Any?>() }
        if (input is Boolean) {
            return null
        }
        return jsGet(input, key)
    }

    /**
     * Set the types of the model
     *
     * @param type `string | undefined`
     */
    public fun setType(type: String?) {
        setTypeImpl(type)
    }

    /**
     * Set the types of the model
     *
     * @param type `string[]` (kept by reference, like upstream; pass a mutable list)
     */
    public fun setType(type: List<String>) {
        setTypeImpl(type)
    }

    // single `setType(type: Any?)` would clash with the `type` property setter on JVM
    private fun setTypeImpl(type: Any?) {
        if (type is List<*>) {
            if (type.isEmpty()) {
                this.type = null
                return
            } else if (type.size == 1) {
                this.type = type[0]
                return
            }
        }
        this.type = type
    }

    /**
     * Removes type(s) from model type
     *
     * @param typesToRemove `string | string[]`
     */
    public fun removeType(typesToRemove: Any) {
        if (typesToRemove is List<*>) {
            for (type in typesToRemove) {
                this.removeType(type!!)
            }
        } else if (this.type != null && jsIncludes(this.type, typesToRemove)) { // QUIRK Q9: string type -> substring match
            val type = this.type
            if (type is List<*>) {
                this.setTypeImpl(
                    type.filterTo(ArrayList()) { el ->
                        !jsStrictEquals(el, typesToRemove)
                    },
                )
            } else {
                this.setType(null)
            }
        }
    }

    /**
     * Adds types to the existing model types.
     *
     * Makes sure to only keep a single type incase of duplicates.
     *
     * @param types which types we should try and add to the existing output (`string[] | string`)
     */
    public fun addTypes(types: Any) {
        val type = this.type
        if (types is List<*>) {
            for (t in types) {
                this.addTypes(t!!)
            }
        } else if (type == null) {
            this.type = types
        } else if (type !is List<*> && !jsStrictEquals(type, types)) {
            this.type = mutableListOf(type, types)
        } else if (type is List<*> && !jsIncludes(type, types)) {
            @Suppress("UNCHECKED_CAST")
            (type as MutableList<Any?>).add(types)
        }
    }

    /**
     * Checks if given property name is required in object
     *
     * @param propertyName given property name
     * @returns {boolean}
     */
    public fun isRequired(propertyName: String): Boolean {
        val required = this.required ?: return false
        return jsIncludes(required, propertyName)
    }

    /**
     * Adds an item to the model.
     *
     * If items already exist the two are merged.
     *
     * @param itemModel
     * @param originalInput corresponding input that got interpreted to this model
     */
    public fun addItem(itemModel: CommonModel, originalInput: Any?) {
        if (this.items != null) {
            Logger.warn(
                "While trying to add item to model ${jsStr(this.`$id`)}, duplicate items found. Merging models together to form a unified item model.",
                itemModel,
                originalInput,
                this,
            )
            this.items = mergeCommonModels(
                this.items as CommonModel,
                itemModel,
                originalInput,
            )
        } else {
            this.items = itemModel
        }
    }

    /**
     * Adds a tuple to the model.
     *
     * If a item already exist it will be merged.
     *
     * @param tupleModel
     * @param originalInput corresponding input that got interpreted to this model
     * @param index
     */
    public fun addItemTuple(tupleModel: CommonModel, originalInput: Any?, index: Int) {
        var modelItems = this.items
        if (modelItems !is MutableList<*>) {
            Logger.warn(
                "Trying to add item tuple to a non-tuple item, will drop existing item model",
                tupleModel,
                originalInput,
                index,
            )
            modelItems = ArrayList<CommonModel>()
        }
        @Suppress("UNCHECKED_CAST")
        modelItems as MutableList<CommonModel?>
        val existingModelAtIndex = modelItems.getOrNull(index)
        if (existingModelAtIndex != null) {
            Logger.warn(
                // QUIRK Q10: single-quoted upstream, `${index}` is printed literally
                "Trying to add item tuple at index \${index} but it was already occupied, merging models",
                tupleModel,
                originalInput,
                index,
            )
            modelItems[index] = mergeCommonModels(
                existingModelAtIndex,
                tupleModel,
                originalInput,
            )
        } else {
            jsArraySet(modelItems, index, tupleModel)
        }
        this.items = modelItems
    }

    /**
     * Adds a union model to the model.
     *
     * @param unionModel
     */
    public fun addItemUnion(unionModel: CommonModel) {
        val union = this.union
        if (union != null) {
            union.add(unionModel)
        } else {
            this.union = mutableListOf(unionModel)
        }
    }

    /**
     * Add enum value to the model.
     *
     * Ensures no duplicates are added.
     *
     * @param enumValue
     */
    public fun addEnum(enumValue: Any?) {
        if (this.enum == null) {
            this.enum = ArrayList()
        }
        val enum = this.enum!!
        if (enum.none { jsSameValueZero(it, enumValue) }) {
            enum.add(enumValue)
        }
    }

    /**
     * Remove enum from model.
     *
     * @param enumsToRemove `any | any[]`; Kotlin `null` = JS `undefined` (no-op).
     */
    public fun removeEnum(enumsToRemove: Any?) {
        val enum = this.enum
        if (enum == null || enumsToRemove == null) {
            return
        }
        if (enumsToRemove is List<*>) {
            for (enumToRemove in enumsToRemove) {
                this.removeEnum(enumToRemove)
            }
            return
        }
        val filteredEnums = enum.filterTo(ArrayList()) { el ->
            !jsStrictEquals(enumsToRemove, el)
        }
        if (filteredEnums.isEmpty()) {
            this.enum = null
        } else {
            this.enum = filteredEnums
        }
    }

    /**
     * Adds a property to the model.
     * If the property already exist the two are merged.
     *
     * @param propertyName
     * @param propertyModel
     * @param originalInput corresponding input that got interpreted to this model
     */
    public fun addProperty(propertyName: String, propertyModel: CommonModel, originalInput: Any?) {
        if (this.properties == null) {
            this.properties = LinkedHashMap()
        }
        val properties = this.properties!!
        // QUIRK Q11 (NOT replicated): upstream `{}[name] !== undefined` is also true for Object.prototype keys
        // (`constructor`, `toString`, ...); not replicable here, plain key lookup.
        if (properties[propertyName] != null) {
            Logger.warn(
                "While trying to add property to model, duplicate properties found. Merging models together for property $propertyName",
                propertyModel,
                originalInput,
                this,
            )
            properties[propertyName] = mergeCommonModels(
                properties[propertyName],
                propertyModel,
                originalInput,
            )
        } else {
            properties[propertyName] = propertyModel
        }
    }

    /**
     * Adds additionalProperty to the model.
     * If another model already exist the two are merged.
     *
     * @param additionalPropertiesModel
     * @param originalInput corresponding input that got interpreted to this model corresponding input that got interpreted to this model
     */
    public fun addAdditionalProperty(additionalPropertiesModel: CommonModel, originalInput: Any?) {
        if (this.additionalProperties != null) {
            Logger.warn(
                "While trying to add additionalProperties to model, but it is already present, merging models together",
                additionalPropertiesModel,
                originalInput,
                this,
            )
            this.additionalProperties = mergeCommonModels(
                this.additionalProperties,
                additionalPropertiesModel,
                originalInput,
            )
        } else {
            this.additionalProperties = additionalPropertiesModel
        }
    }

    /**
     * Adds a patternProperty to the model.
     * If the pattern already exist the two models are merged.
     *
     * @param pattern
     * @param patternModel
     * @param originalInput corresponding input that got interpreted to this model
     */
    public fun addPatternProperty(pattern: String, patternModel: CommonModel, originalInput: Any?) {
        if (this.patternProperties == null) {
            this.patternProperties = LinkedHashMap()
        }
        val patternProperties = this.patternProperties!!
        if (patternProperties[pattern] != null) {
            Logger.warn(
                "While trying to add patternProperty to model, duplicate patterns found. Merging pattern models together for pattern $pattern",
                patternModel,
                originalInput,
                this,
            )
            patternProperties[pattern] = mergeCommonModels(
                patternProperties[pattern],
                patternModel,
                originalInput,
            )
        } else {
            patternProperties[pattern] = patternModel
        }
    }

    /**
     * Adds additionalItems to the model.
     * If another model already exist the two are merged.
     *
     * @param additionalItemsModel
     * @param originalInput corresponding input that got interpreted to this model
     */
    public fun addAdditionalItems(additionalItemsModel: CommonModel, originalInput: Any?) {
        if (this.additionalItems != null) {
            Logger.warn(
                "While trying to add additionalItems to model, but it is already present, merging models together",
                additionalItemsModel,
                originalInput,
                this,
            )
            this.additionalItems = mergeCommonModels(
                this.additionalItems,
                additionalItemsModel,
                originalInput,
            )
        } else {
            this.additionalItems = additionalItemsModel
        }
    }

    /**
     * Adds another model this model should extend.
     *
     * It is only allowed to extend if the other model have $id and is not already being extended.
     *
     * @param extendedModel
     */
    public fun addExtendedModel(extendedModel: CommonModel) {
        if (extendedModel.`$id` == null || idIncludesAnonymousSchema(extendedModel)) {
            Logger.error(
                "Found no \$id for allOf model and cannot extend the existing model, this should never happen.",
                this,
                extendedModel,
            )
            return
        }

        if (this.extend?.find { commonModel -> commonModel.`$id` == extendedModel.`$id` } != null) {
            Logger.info(
                "${jsStr(this.`$id`)} model already extends model ${extendedModel.`$id`}.",
                this,
                extendedModel,
            )
            return
        }
        this.extend = this.extend ?: ArrayList()
        this.extend!!.add(extendedModel)
    }

    public companion object {
        /**
         * Takes a deep copy of the input object and converts it to an instance of CommonModel.
         *
         * @param object to transform (map-contract `Map` or CommonModel)
         * @returns CommonModel instance of the object
         */
        public fun toCommonModel(`object`: Any): CommonModel {
            val convertedSchema = internalToSchema(`object`)
            if (convertedSchema is CommonModel) {
                return convertedSchema
            }
            throw Exception("Could not convert input to expected copy of CommonModel")
        }

        // Objects = map-contract Map or CommonModel instance; arrays = List.
        private fun internalToSchema(
            `object`: Any?,
            seenSchemas: IdentityMap<Any, CommonModel> = IdentityMap(),
        ): Any? {
            // if primitive types return as is
            if (`object` == null || (`object` !is Map<*, *> && `object` !is List<*> && `object` !is CommonModel)) {
                return `object`
            }

            seenSchemas[`object`]?.let { return it }

            if (`object` is List<*>) {
                val copy = ArrayList<Any?>(`object`.size)
                for (item in `object`) {
                    copy.add(internalToSchema(item, seenSchemas))
                }
                return copy
            }
            //Nothing else left then to create an object
            val schema = CommonModel()
            seenSchemas[`object`] = schema
            for ((propName, prop) in objectEntries(`object`)) {
                // (`prop === undefined` -> continue: absent keys are not iterated)
                var copyProp: Any? = prop
                // Ignore value properties (those with `any` type) as they should be saved as is regardless of value
                // QUIRK Q12: `const` IS deep-copied: object/array const values become CommonModel / copied arrays.
                if (propName != "originalInput" && propName != "enum") {
                    if (propName == "properties" || propName == "patternProperties") {
                        val copyMap = LinkedHashMap<String, Any?>()
                        for ((propName2, prop2) in objectEntries(prop)) {
                            copyMap[propName2] = internalToSchema(prop2, seenSchemas)
                        }
                        copyProp = copyMap
                    } else {
                        copyProp = internalToSchema(prop, seenSchemas)
                    }
                }
                schema.props[propName] = copyProp
            }
            return schema
        }

        /**
         * Returns true if the $id of a CommonModel includes anonymous_schema
         *
         * @param commonModel
         */
        private fun idIncludesAnonymousSchema(commonModel: CommonModel): Boolean =
            commonModel.`$id`?.contains("anonymous_schema") == true

        /**
         * Merge two common model properties together
         *
         * @param mergeTo
         * @param mergeFrom
         * @param originalInput corresponding input that got interpreted to this model
         * @param alreadyIteratedModels
         */
        private fun mergeProperties(
            mergeTo: CommonModel,
            mergeFrom: CommonModel,
            originalInput: Any?,
            alreadyIteratedModels: IdentityMap<CommonModel, CommonModel> = IdentityMap(),
            options: MergingOptions = defaultMergingOptions,
        ) {
            if (!jsTruthy(mergeTo.properties)) {
                mergeTo.properties = mergeFrom.properties
                return
            }

            if (!jsTruthy(mergeFrom.properties)) {
                return
            }

            mergeTo.properties = LinkedHashMap(mergeTo.properties!!)

            for ((propName, propValue) in mergeFrom.properties!!.entries.toList()) {
                val toProperties = mergeTo.properties!!
                if (!jsTruthy(toProperties[propName])) {
                    toProperties[propName] = propValue
                } else {
                    Logger.warn(
                        "Found duplicate properties $propName for model. Model property from ${
                            idOrUnknown(mergeFrom)
                        } merged into ${idOrUnknown(mergeTo)}",
                        mergeTo,
                        mergeFrom,
                        originalInput,
                    )

                    // takes a deep copy of the mergeTo model if the id of mergeTo is anonymous to avoid carrying over properties to other models
                    val mergeToModel = if (idIncludesAnonymousSchema(toProperties[propName]!!)) {
                        toCommonModel(toProperties[propName]!!)
                    } else {
                        toProperties[propName]!!
                    }

                    val mergedModel = mergeCommonModels(
                        mergeToModel,
                        propValue,
                        originalInput,
                        alreadyIteratedModels,
                        options,
                    )

                    // QUIRK Q13: falsy const (0, false, "") is not re-applied
                    if (jsTruthy(propValue.const)) {
                        mergeTo.properties!![propName] = toCommonModel(mergedModel)
                        mergeTo.properties!![propName]!!.const = propValue.const
                    } else {
                        mergeTo.properties!![propName] = mergedModel
                    }
                }
            }
        }

        /**
         * Merge two common model additionalProperties together
         *
         * @param mergeTo
         * @param mergeFrom
         * @param originalInput corresponding input that got interpreted to this model
         * @param alreadyIteratedModels
         */
        private fun mergeAdditionalProperties(
            mergeTo: CommonModel,
            mergeFrom: CommonModel,
            originalInput: Any?,
            alreadyIteratedModels: IdentityMap<CommonModel, CommonModel> = IdentityMap(),
            options: MergingOptions = defaultMergingOptions,
        ) {
            val mergeToAdditionalProperties = mergeTo.additionalProperties
            val mergeFromAdditionalProperties = mergeFrom.additionalProperties
            if (mergeFromAdditionalProperties != null) {
                if (mergeToAdditionalProperties == null) {
                    mergeTo.additionalProperties = mergeFromAdditionalProperties
                } else {
                    Logger.warn(
                        "Found duplicate additionalProperties for model. additionalProperties from ${
                            idOrUnknown(mergeFrom)
                        } merged into ${idOrUnknown(mergeTo)}",
                        mergeTo,
                        mergeFrom,
                        originalInput,
                    )
                    mergeTo.additionalProperties = mergeCommonModels(
                        mergeToAdditionalProperties,
                        mergeFromAdditionalProperties,
                        originalInput,
                        alreadyIteratedModels,
                        options,
                    )
                }
            }
        }

        /**
         * Merge two common model additionalItems together
         *
         * @param mergeTo
         * @param mergeFrom
         * @param originalInput corresponding input that got interpreted to this model
         * @param alreadyIteratedModels
         */
        private fun mergeAdditionalItems(
            mergeTo: CommonModel,
            mergeFrom: CommonModel,
            originalInput: Any?,
            alreadyIteratedModels: IdentityMap<CommonModel, CommonModel> = IdentityMap(),
            options: MergingOptions = defaultMergingOptions,
        ) {
            val mergeToAdditionalItems = mergeTo.additionalItems
            val mergeFromAdditionalItems = mergeFrom.additionalItems
            if (mergeFromAdditionalItems != null) {
                if (mergeToAdditionalItems == null) {
                    mergeTo.additionalItems = mergeFromAdditionalItems
                } else {
                    Logger.warn(
                        "Found duplicate additionalItems for model. additionalItems from ${
                            idOrUnknown(mergeFrom)
                        } merged into ${idOrUnknown(mergeTo)}",
                        mergeTo,
                        mergeFrom,
                        originalInput,
                    )
                    mergeTo.additionalItems = mergeCommonModels(
                        mergeToAdditionalItems,
                        mergeFromAdditionalItems,
                        originalInput,
                        alreadyIteratedModels,
                        options,
                    )
                }
            }
        }

        /**
         * Merge items together, prefer tuples over simple array since it is more strict.
         *
         * @param mergeTo
         * @param mergeFrom
         * @param originalInput corresponding input that got interpreted to this model
         * @param alreadyIteratedModels
         */
        @Suppress("UNCHECKED_CAST")
        private fun mergeItems(
            mergeTo: CommonModel,
            mergeFrom: CommonModel,
            originalInput: Any?,
            alreadyIteratedModels: IdentityMap<CommonModel, CommonModel> = IdentityMap(),
            options: MergingOptions = defaultMergingOptions,
        ) {
            if (mergeFrom.items == null) {
                return
            }
            if (mergeFrom.items is List<*> && (mergeFrom.items as List<*>).isEmpty()) {
                return
            }
            if (mergeTo.items == null) {
                mergeTo.items = mergeFrom.items
                return
            }
            val mergeToItems = mergeTo.items

            //mergeFrom and mergeTo is not tuple
            if (mergeFrom.items !is List<*> && mergeToItems !is List<*>) {
                mergeTo.items = mergeCommonModels(
                    mergeToItems as CommonModel,
                    mergeFrom.items as CommonModel,
                    originalInput,
                    alreadyIteratedModels,
                    options,
                )
            }

            //mergeFrom and mergeTo is tuple
            if (mergeFrom.items is List<*> && mergeToItems is List<*>) {
                val fromItems = mergeFrom.items as List<CommonModel>
                var index = 0
                while (index < fromItems.size) { // live array iterator
                    val mergeFromTupleModel = fromItems[index]
                    val target = mergeTo.items as MutableList<CommonModel?> // JS evaluates the target first
                    jsArraySet(
                        target,
                        index,
                        mergeCommonModels(
                            mergeToItems.getOrNull(index) as CommonModel?,
                            mergeFromTupleModel,
                            originalInput,
                            alreadyIteratedModels,
                            options,
                        ),
                    )
                    index++
                }
            }

            //mergeFrom is a tuple && mergeTo is not, use mergeFrom items (the tuple is prioritized)
            if (mergeFrom.items is List<*> && mergeToItems !is List<*>) {
                mergeTo.items = mergeFrom.items
            }
            //mergeFrom is not tuple && mergeTo is, do nothing
        }

        /**
         * Merge two common model pattern properties together
         *
         * @param mergeTo
         * @param mergeFrom
         * @param originalInput corresponding input that got interpreted to this model
         * @param alreadyIteratedModels
         */
        private fun mergePatternProperties(
            mergeTo: CommonModel,
            mergeFrom: CommonModel,
            originalInput: Any?,
            alreadyIteratedModels: IdentityMap<CommonModel, CommonModel> = IdentityMap(),
            options: MergingOptions = defaultMergingOptions,
        ) {
            val mergeToPatternProperties = mergeTo.patternProperties
            val mergeFromPatternProperties = mergeFrom.patternProperties
            if (mergeFromPatternProperties != null) {
                if (mergeToPatternProperties == null) {
                    mergeTo.patternProperties = mergeFromPatternProperties
                } else {
                    for ((pattern, patternModel) in mergeFromPatternProperties.entries.toList()) {
                        if (mergeToPatternProperties[pattern] != null) {
                            Logger.warn(
                                "Found duplicate pattern $pattern for model. Model pattern for ${
                                    idOrUnknown(mergeFrom)
                                } merged into ${idOrUnknown(mergeTo)}",
                                mergeTo,
                                mergeFrom,
                                originalInput,
                            )
                            mergeToPatternProperties[pattern] = mergeCommonModels(
                                mergeToPatternProperties[pattern],
                                patternModel,
                                originalInput,
                                alreadyIteratedModels,
                                options,
                            )
                        } else {
                            mergeToPatternProperties[pattern] = patternModel
                        }
                    }
                }
            }
        }

        /**
         * Merge types together
         *
         * @param mergeTo
         * @param mergeFrom
         */
        private fun mergeTypes(mergeTo: CommonModel, mergeFrom: CommonModel) {
            //Only add the types that do not already exist
            val addToType = { type: Any? ->
                val toType = mergeTo.type
                // QUIRK Q9: string type -> substring match
                if (toType != null && !jsIncludes(toType, type)) {
                    if (toType is List<*>) {
                        @Suppress("UNCHECKED_CAST")
                        (toType as MutableList<Any?>).add(type)
                    } else {
                        mergeTo.type = mutableListOf(toType, type)
                    }
                }
            }
            val fromType = mergeFrom.type
            if (fromType != null) {
                if (mergeTo.type == null) {
                    mergeTo.type = fromType
                } else if (fromType is List<*>) {
                    for (type in fromType.toList()) {
                        addToType(type)
                    }
                } else {
                    addToType(fromType)
                }
            }
        }

        /**
         * Only merge if left side is undefined and right side is sat OR both sides are defined
         *
         * @param mergeTo
         * @param mergeFrom
         * @param originalInput corresponding input that got interpreted to this model
         * @param alreadyIteratedModels
         */
        public fun mergeCommonModels(
            mergeTo: CommonModel?,
            mergeFrom: CommonModel,
            originalInput: Any?,
            options: MergingOptions = defaultMergingOptions,
        ): CommonModel = mergeCommonModels(mergeTo, mergeFrom, originalInput, IdentityMap(), options)

        /** Upstream signature (`alreadyIteratedModels: Map<CommonModel, CommonModel>`); identity map is internal. */
        internal fun mergeCommonModels(
            mergeTo: CommonModel?,
            mergeFrom: CommonModel,
            originalInput: Any?,
            alreadyIteratedModels: IdentityMap<CommonModel, CommonModel>,
            options: MergingOptions = defaultMergingOptions,
        ): CommonModel {
            if (mergeTo == null) {
                return mergeFrom
            }
            Logger.debug(
                "Merging model ${idOrUnknown(mergeFrom)} into ${idOrUnknown(mergeTo)}",
                mergeTo,
                mergeFrom,
                originalInput,
            )
            alreadyIteratedModels[mergeFrom]?.let { return it }
            alreadyIteratedModels[mergeFrom] = mergeTo

            mergeAdditionalProperties(mergeTo, mergeFrom, originalInput, alreadyIteratedModels, options)
            mergePatternProperties(mergeTo, mergeFrom, originalInput, alreadyIteratedModels, options)
            mergeAdditionalItems(mergeTo, mergeFrom, originalInput, alreadyIteratedModels, options)
            mergeProperties(mergeTo, mergeFrom, originalInput, alreadyIteratedModels, options)
            mergeItems(mergeTo, mergeFrom, originalInput, alreadyIteratedModels, options)
            mergeTypes(mergeTo, mergeFrom)

            val fromEnum = mergeFrom.enum
            if (fromEnum != null) {
                mergeTo.enum = jsUnique(mergeTo.enum.orEmpty() + fromEnum)
            }

            // QUIRK Q13: falsy const (0, false, "") is replaced by mergeFrom.const (often undefined)
            assignOr(mergeTo, mergeFrom, "const")

            if (mergeFrom.required != null && options.constrictModels == true) {
                @Suppress("UNCHECKED_CAST")
                mergeTo.required = jsUnique(mergeTo.required.orEmpty() + mergeFrom.required!!) as MutableList<String>
            }

            assignOr(mergeTo, mergeFrom, "format")

            if (idIncludesAnonymousSchema(mergeTo) && !idIncludesAnonymousSchema(mergeFrom)) {
                mergeTo.`$id` = mergeFrom.`$id`
            } else {
                assignOr(mergeTo, mergeFrom, "\$id")
            }
            mergeTo.extend = mergeTo.extend ?: mergeFrom.extend
            mergeTo.originalInput = originalInput
            return mergeTo
        }

        /** `mergeTo[key] = mergeTo[key] || mergeFrom[key]` (keeps JS `null` vs `undefined`). */
        private fun assignOr(mergeTo: CommonModel, mergeFrom: CommonModel, key: String) {
            if (jsTruthy(mergeTo.props[key])) return
            if (mergeFrom.props.containsKey(key)) {
                mergeTo.props[key] = mergeFrom.props[key]
            } else {
                mergeTo.props.remove(key)
            }
        }

        /** `${model.$id || 'unknown'}` */
        private fun idOrUnknown(model: CommonModel): String =
            jsOr(model.`$id`) { "unknown" } as String

        /** JS `Object.entries(value)` for map-contract values. */
        private fun objectEntries(value: Any?): List<Pair<String, Any?>> = when (value) {
            // upstream throws TypeError (`Object.entries(null)`)
            null -> throw Exception("Cannot convert undefined or null to object")
            is Map<*, *> -> value.entries.map { it.key.toString() to it.value }
            is CommonModel -> value.props.entries.map { it.key to it.value }
            is List<*> -> value.mapIndexed { i, v -> i.toString() to v }
            is String -> value.mapIndexed { i, c -> i.toString() to c.toString() }
            else -> emptyList()
        }
    }
}

/** `${value}` for an optional string (undefined -> "undefined"). */
private fun jsStr(value: String?): String = value ?: "undefined"

/** JS `obj[key]` for map-contract values / CommonModel. */
private fun jsGet(obj: Any?, key: String): Any? = when (obj) {
    is Map<*, *> -> obj[key]
    is CommonModel -> obj.props[key]
    is List<*> -> key.toIntOrNull()?.takeIf { it.toString() == key }?.let { obj.getOrNull(it) }
    is String -> key.toIntOrNull()?.takeIf { it.toString() == key }?.let { obj.getOrNull(it)?.toString() }
    else -> null
}

/**
 * JS `array[index] = value`. Writing past the end would create holes (sparse array): not representable,
 * unreachable from the interpreter (tuple indexes are added in order).
 */
private fun <T> jsArraySet(array: MutableList<T>, index: Int, value: T) {
    when {
        index < array.size -> array[index] = value
        index == array.size -> array.add(value)
        else -> throw IndexOutOfBoundsException("sparse array write at $index (size ${array.size})")
    }
}

private fun <T> prop(name: String): ReadWriteProperty<CommonModel, T?> =
    object : ReadWriteProperty<CommonModel, T?> {
        @Suppress("UNCHECKED_CAST")
        override fun getValue(thisRef: CommonModel, property: KProperty<*>): T? = thisRef.props[name] as T?
        override fun setValue(thisRef: CommonModel, property: KProperty<*>, value: T?) {
            if (value == null) thisRef.props.remove(name) else thisRef.props[name] = value
        }
    }
