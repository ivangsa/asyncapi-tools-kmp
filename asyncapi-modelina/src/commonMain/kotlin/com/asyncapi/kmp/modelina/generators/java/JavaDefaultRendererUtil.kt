package com.asyncapi.kmp.modelina.generators.java

import com.asyncapi.kmp.modelina.jscompat.jsToString
import com.asyncapi.kmp.modelina.jscompat.jsonValueEquals
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectPropertyModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedReferenceModel

// Upstream: src/generators/java/JavaDefaultRendererUtil.ts (static class -> top-level function).

/** Field declaration initialized with the property's JSON `default`, parsed per Java type. */
internal fun renderFieldWithDefault(property: ConstrainedObjectPropertyModel): String {
    val model = property.property
    val type = model.type
    val name = property.propertyName
    val default = (model.originalInput as? Map<*, *>)?.get("default")
    val defaultText = jsToString(default)
    return when {
        type == "LocalDate" -> "private $type $name = LocalDate.parse(\"$defaultText\");"
        type == "OffsetTime" -> "private $type $name = OffsetTime.parse(\"$defaultText\");"
        model.options.format == "date-time" && type == "java.time.OffsetDateTime" ->
            "private $type $name = java.time.OffsetDateTime.parse(\"$defaultText\");"
        model.options.format == "date-time" && type == "Instant" -> "private $type $name = Instant.parse(\"$defaultText\");"
        type == "UUID" -> "private $type $name = UUID.fromString(\"$defaultText\");"
        type == "String" -> "private $type $name = \"$defaultText\";"
        type == "BigDecimal" -> "private $type $name = new BigDecimal($defaultText);"
        model is ConstrainedReferenceModel && model.ref is ConstrainedEnumModel -> {
            val defaultEnumValue = (model.ref as ConstrainedEnumModel).values.firstOrNull { jsonValueEquals(it.originalInput, default) }
            if (defaultEnumValue == null) "private $type $name;" else "private $type $name = $type.${defaultEnumValue.key};"
        }
        else -> "private $type $name = $defaultText;"
    }
}
