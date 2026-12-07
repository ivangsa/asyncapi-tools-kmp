@file:JvmName("PythonPresets")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.python

import com.asyncapi.kmp.modelina.jscompat.jsToString
import com.asyncapi.kmp.modelina.metamodel.ConstrainedConst
import com.asyncapi.kmp.modelina.metamodel.ConstrainedDictionaryModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectPropertyModel
import com.asyncapi.kmp.modelina.metamodel.DictionarySerialization
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

// Upstream: src/generators/python/presets/Pydantic.ts

private fun formatPythonConstValue(constValue: Any?): String = when (constValue) {
    is String -> "'$constValue'"
    is Boolean -> if (constValue) "True" else "False"
    else -> jsToString(constValue)
}

private fun isUnwrappedDictionary(property: ConstrainedObjectPropertyModel): Boolean {
    val model = property.property
    return model is ConstrainedDictionaryModel && model.serializationType == DictionarySerialization.UNWRAP
}

/**
 * `Field(...)` arguments: description, const default (frozen) or `None` default when optional, `exclude` for
 * unwrapped dictionaries, `alias` when the property name was constrained.
 *
 * QUIRK Q102 (fixed): upstream reads `originalInput['description']` unguarded (TypeError for models without
 * `originalInput`, e.g. Avro); ours: no description.
 */
private fun buildFieldArgs(property: ConstrainedObjectPropertyModel, isOptional: Boolean, constOptions: ConstrainedConst?): List<String> {
    val decoratorArgs = mutableListOf<String>()
    val description = (property.property.originalInput as? Map<*, *>)?.get("description")
    if (description != null && description != "") {
        decoratorArgs += "description='''${jsToString(description)}'''"
    }
    if (constOptions != null) {
        decoratorArgs += "default=${formatPythonConstValue(constOptions.originalInput)}"
        decoratorArgs += "frozen=True"
    } else if (isOptional) {
        decoratorArgs += "default=None"
    }
    val isUnwrappedDict = isUnwrappedDictionary(property)
    if (isUnwrappedDict) {
        decoratorArgs += "exclude=True"
    }
    if (property.propertyName != property.unconstrainedPropertyName && !isUnwrappedDict) {
        decoratorArgs += "alias='''${property.unconstrainedPropertyName}'''"
    }
    return decoratorArgs
}

/** Serializer/validator that (un)wraps the [dictionary] property's entries into the object's own keys. */
private fun unwrapFunctions(
    dictionary: String,
    allProperties: Collection<String>,
    jsonProperties: Collection<String>,
    content: String,
): String = """@model_serializer(mode='wrap')
def custom_serializer(self, handler):
  serialized_self = handler(self)
  $dictionary = getattr(self, "$dictionary")
  if $dictionary is not None:
    for key, value in $dictionary.items():
      # Never overwrite existing values, to avoid clashes
      if not key in serialized_self:
        serialized_self[key] = value

  return serialized_self

@model_validator(mode='before')
@classmethod
def unwrap_$dictionary(cls, data):
  if not isinstance(data, dict):
    data = data.model_dump()
  json_properties = list(data.keys())
  known_object_properties = [${allProperties.joinToString(", ") { "'$it'" }}]
  unknown_object_properties = [element for element in json_properties if element not in known_object_properties]
  # Ignore attempts that validate regular models, only when unknown input is used we add unwrap extensions
  if len(unknown_object_properties) == 0: 
    return data
  
  known_json_properties = [${jsonProperties.joinToString(", ") { "'$it'" }}]
  $dictionary = data.get('$dictionary', {})
  for obj_key in unknown_object_properties:
    if not known_json_properties.__contains__(obj_key):
      $dictionary[obj_key] = data.pop(obj_key, None)
  data['$dictionary'] = $dictionary
  return data
$content"""

private val PythonPydanticClassPreset: PythonClassPreset = PythonClassPreset(
    self = { args ->
        val renderer = args.renderer
        renderer.dependencyManager.addDependency("from typing import Optional, Any")
        renderer.dependencyManager.addDependency("from pydantic import BaseModel, Field")
        val name = args.model.name
        renderer.defaultSelf().replaceFirst("class $name:", "class $name(BaseModel):")
    },
    property = { args ->
        val property = args.property
        val renderer = args.renderer
        val constOptions = property.property.options.const
        val isOptional = !property.required || property.property.options.isNullable
        var type = property.property.type
        if (isOptional) {
            type = "Optional[$type]"
        }
        if (constOptions != null) {
            renderer.dependencyManager.addDependency("from typing import Literal")
            type = "Literal[${formatPythonConstValue(constOptions.originalInput)}]"
        }
        type = renderer.renderPropertyType(args.model.type, type)
        val decoratorArgs = buildFieldArgs(property, isOptional, constOptions)
        "${property.propertyName}: $type = Field(${decoratorArgs.joinToString(", ")})"
    },
    ctor = { "" },
    getter = { "" },
    setter = { "" },
    additionalContent = { args ->
        val model = args.model
        // the last unwrapped dictionary property wins, like upstream
        val dictionaryModel = model.properties.values.lastOrNull(::isUnwrappedDictionary)
        if (dictionaryModel == null) {
            args.content
        } else {
            args.renderer.dependencyManager.addDependency("from pydantic import model_serializer, model_validator")
            unwrapFunctions(
                dictionaryModel.propertyName,
                model.properties.keys,
                model.properties.values.map { it.unconstrainedPropertyName },
                args.content,
            )
        }
    },
)

/** Shared instance: the default union type mapping checks for it (`Annotated[Union[...], Field(discriminator=...)]`). */
internal val PythonPydanticPreset: PythonPreset = PythonPreset(classPreset = PythonPydanticClassPreset)

/**
 * Preset rendering Pydantic models: `BaseModel` subclasses with `Field(...)` attributes (no constructor or
 * accessors), `Literal` const types, discriminated unions and unwrapped additional properties. Upstream:
 * `PYTHON_PYDANTIC_PRESET`.
 */
public fun pythonPydanticPreset(): PythonPreset = PythonPydanticPreset
