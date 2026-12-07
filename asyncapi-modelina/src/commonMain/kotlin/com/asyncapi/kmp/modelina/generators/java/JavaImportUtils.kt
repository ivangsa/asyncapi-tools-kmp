package com.asyncapi.kmp.modelina.generators.java

import com.asyncapi.kmp.modelina.metamodel.ConstrainedArrayModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectPropertyModel

// Upstream: src/generators/java/JavaImportUtils.ts (static class -> internal functions).

internal fun addCollectionDependencies(
    options: JavaOptions,
    properties: Map<String, ConstrainedObjectPropertyModel>,
    dependencyManager: JavaDependencyManager,
) {
    var needsList = false
    var needsSet = false
    for (prop in properties.values) {
        val propertyModel = prop.property
        if (propertyModel is ConstrainedArrayModel && options.collectionType == JavaCollectionType.LIST) {
            val isUnique = (propertyModel.originalInput as? Map<*, *>)?.get("uniqueItems") == true
            if (isUnique) needsSet = true else needsList = true
        }
    }
    if (needsList) dependencyManager.addDependency("import java.util.List;")
    if (needsSet) dependencyManager.addDependency("import java.util.Set;")
}

internal fun addDependenciesForStringTypes(
    properties: Map<String, ConstrainedObjectPropertyModel>,
    dependencyManager: JavaDependencyManager,
) {
    fun containsFormat(format: String) = properties.values.any { it.property.options.format == format }
    if (containsFormat("date")) dependencyManager.addDependency("import java.time.LocalDate;")
    if (containsFormat("time")) dependencyManager.addDependency("import java.time.OffsetTime;")
    if (containsFormat("duration")) dependencyManager.addDependency("import java.time.Duration;")
    if (containsFormat("uuid")) dependencyManager.addDependency("import java.util.UUID;")
}
