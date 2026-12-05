package com.asyncapi.kmp.modelina.render

import com.asyncapi.kmp.modelina.metamodel.ConstrainedDictionaryModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectPropertyModel
import com.asyncapi.kmp.modelina.metamodel.DictionarySerialization

// Port of `helpers/FilterHelpers.ts`. TS `[string, T][]` tuples -> `Pair`.

/**
 * Filter out all properties that are dictionary models with unwrap serialization type.
 */
internal fun getNormalProperties(
    properties: Map<String, ConstrainedObjectPropertyModel>,
): List<Pair<String, ConstrainedObjectPropertyModel>> =
    properties.entries.map { it.key to it.value }.filter { (_, value) ->
        val property = value.property
        property !is ConstrainedDictionaryModel ||
            (property is ConstrainedDictionaryModel && property.serializationType != DictionarySerialization.UNWRAP)
    }

/**
 * Filter out all properties that are dictionary models with unwrap serialization type.
 */
internal fun getDictionary(
    properties: Map<String, ConstrainedObjectPropertyModel>,
): List<Pair<String, ConstrainedObjectPropertyModel>> =
    properties.entries.map { it.key to it.value }.filter { (_, value) ->
        val property = value.property
        property is ConstrainedDictionaryModel && property.serializationType == DictionarySerialization.UNWRAP
    }

/**
 * Filter properties and return unconstrained property names for each property
 */
internal fun getOriginalPropertyList(
    properties: Map<String, ConstrainedObjectPropertyModel>,
): List<String> = properties.entries.map { (_, model) -> model.unconstrainedPropertyName }
