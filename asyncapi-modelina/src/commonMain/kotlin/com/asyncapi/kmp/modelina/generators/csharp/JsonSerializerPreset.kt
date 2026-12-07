@file:JvmName("CSharpPresets")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.csharp

import com.asyncapi.kmp.modelina.jscompat.pascalCase
import com.asyncapi.kmp.modelina.metamodel.ConstrainedDictionaryModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectPropertyModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedReferenceModel
import com.asyncapi.kmp.modelina.metamodel.DictionarySerialization
import com.asyncapi.kmp.modelina.render.PresetHook
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

// Upstream: src/generators/csharp/presets/JsonSerializerPreset.ts (`CSHARP_JSON_SERIALIZER_PRESET` -> factory).

/** The model references an enum, which needs the enum extension methods to (de)serialize. */
internal fun isEnumReference(model: ConstrainedMetaModel): Boolean =
    model is ConstrainedReferenceModel && model.ref is ConstrainedEnumModel

/** The model is a dictionary whose entries are written as properties of the enclosing object. */
internal fun isUnwrappedDictionary(model: ConstrainedMetaModel): Boolean =
    model is ConstrainedDictionaryModel && model.serializationType == DictionarySerialization.UNWRAP

private fun renderSerializeProperty(modelInstanceVariable: String, model: ConstrainedObjectPropertyModel): String {
    //Special case where a referenced enum model need to be accessed
    val value = if (isEnumReference(model.property)) {
        "$modelInstanceVariable${if (model.required) "" else "?"}.GetValue()"
    } else {
        modelInstanceVariable
    }
    return "JsonSerializer.Serialize(writer, $value, options);"
}

private fun renderSerializeProperties(model: ConstrainedObjectModel): String = model.properties.entries.joinToString("") { (propertyName, propertyModel) ->
    val modelInstanceVariable = "value.${pascalCase(propertyName)}"
    if (isUnwrappedDictionary(propertyModel.property)) {
        """// Unwrap dictionary properties
if ($modelInstanceVariable != null) {
  foreach (var unwrappedProperty in $modelInstanceVariable)
  {
    // Ignore any unwrapped properties which might already be part of the core properties
    if (properties.Any(prop => prop.Name == unwrappedProperty.Key))
    {
        continue;
    }
    // Write property name and let the serializer serialize the value itself
    writer.WritePropertyName(unwrappedProperty.Key);
    ${renderSerializeProperty("unwrappedProperty.Value", propertyModel)}
  }
}"""
    } else {
        """if($modelInstanceVariable != null) {
  // write property name and let the serializer serialize the value itself
  writer.WritePropertyName("${propertyModel.unconstrainedPropertyName}");
  ${renderSerializeProperty(modelInstanceVariable, propertyModel)}
}
"""
    }
}

private fun renderPropertiesList(model: ConstrainedObjectModel, renderer: CSharpClassRenderer): String {
    val unwrappedDictionaryProperties = model.properties.values
        .filter { isUnwrappedDictionary(it.property) }
        .map { "prop.Name != \"${pascalCase(it.propertyName)}\"" }
    if (unwrappedDictionaryProperties.isEmpty()) return "var properties = value.GetType().GetProperties();"
    renderer.dependencyManager.addDependency("using System.Linq;")
    return "var properties = value.GetType().GetProperties().Where(prop => ${unwrappedDictionaryProperties.joinToString(" && ")});"
}

/** Render `serialize` function based on model. */
private fun renderSerialize(renderer: CSharpClassRenderer, model: ConstrainedObjectModel): String {
    val serializeProperties = renderSerializeProperties(model)
    val propertiesList = renderPropertiesList(model, renderer)
    return """public override void Write(Utf8JsonWriter writer, ${model.name} value, JsonSerializerOptions options)
{
  if (value == null)
  {
    JsonSerializer.Serialize(writer, null, options);
    return;
  }
  $propertiesList
  
  writer.WriteStartObject();

${renderer.indent(serializeProperties)}

  writer.WriteEndObject();
}"""
}

private fun renderDeserializeProperty(model: ConstrainedObjectPropertyModel): String {
    //Referenced enums is the only one who need custom serialization
    if (isEnumReference(model.property)) {
        val name = model.property.name
        return "${name}Extensions.To$name(JsonSerializer.Deserialize<dynamic>(ref reader, options))"
    }
    return "JsonSerializer.Deserialize<${model.property.type}>(ref reader, options)"
}

private fun renderDeserializeProperties(model: ConstrainedObjectModel): String = model.properties.entries.mapNotNull { (prop, propModel) ->
    val pascalProp = pascalCase(prop)
    val property = propModel.property
    //Unwrapped dictionary properties, need to be unwrapped in JSON
    if (property is ConstrainedDictionaryModel && property.serializationType == DictionarySerialization.UNWRAP) {
        """if(instance.$pascalProp == null) { instance.$pascalProp = new Dictionary<${property.key.type}, ${property.value.type}>(); }
      var deserializedValue = ${renderDeserializeProperty(propModel)};
      instance.$pascalProp.Add(propertyName, deserializedValue);
      continue;"""
    } else if (constValueOf(property) != null) { // QUIRK Q60 (fixed): only consts with a rendered value
        null
    } else {
        """if (propertyName == "${propModel.unconstrainedPropertyName}")
  {
    var value = ${renderDeserializeProperty(propModel)};
    instance.$pascalProp = value;
    continue;
  }"""
    }
}.joinToString("\n")

/** Render `deserialize` function based on model. */
private fun renderDeserialize(renderer: CSharpClassRenderer, model: ConstrainedObjectModel): String {
    val deserializeProperties = renderDeserializeProperties(model)
    return """public override ${model.name} Read(ref Utf8JsonReader reader, System.Type typeToConvert, JsonSerializerOptions options)
{
  if (reader.TokenType != JsonTokenType.StartObject)
  {
    throw new JsonException("Unexpected start of JSON");
  }

  var instance = new ${model.name}();
  
  while (reader.Read())
  {
    if (reader.TokenType == JsonTokenType.EndObject)
    {
      return instance;
    }

    // Get the key.
    if (reader.TokenType != JsonTokenType.PropertyName)
    {
      throw new JsonException("Unexpected property name token in JSON");
    }

    string propertyName = reader.GetString();
${renderer.indent(deserializeProperties, 4)}
    // Gracefully handle/ignore unknown fields
    JsonSerializer.Deserialize<JsonElement>(ref reader, options);
  }
  
  throw new JsonException("Unexpected end of JSON");
}"""
}

/** Makes `To<Enum>(dynamic? value)` accept `JsonElement` values: inserted before the `switch (value)`. */
private fun renderDynamicValueConverter(content: String): String {
    // upstream `slice(0, -1)` when absent: insert before the last character
    val index = content.indexOf("switch (value)").let { if (it < 0) maxOf(content.length - 1, 0) else it }
    return content.substring(0, index) + """if (value is JsonElement jsonElement)
    {
      if (jsonElement.ValueKind == JsonValueKind.String)
      {
        value = jsonElement.GetString();
      }
      else if (jsonElement.ValueKind == JsonValueKind.Number)
      {
        value = jsonElement.GetInt32();
      }
      else if (jsonElement.ValueKind == JsonValueKind.False || jsonElement.ValueKind == JsonValueKind.True)
      {
        value = jsonElement.GetBoolean();
      }
      else if (jsonElement.ValueKind == JsonValueKind.Object)
      {
        value = jsonElement.ToString();
      }
      else
      {
        return null;
      }
    }

    """ + content.substring(index)
}

/**
 * Preset which adds `Serialize` and `Deserialize` functions and a System.Text.Json converter to classes, and
 * `JsonElement` support to enum conversions.
 */
public fun csharpJsonSerializerPreset(): CSharpPreset = CSharpPreset(
    classPreset = CSharpClassPreset(
        additionalContent = PresetHook { args ->
            val model = args.model
            val supportFunctions = """public string Serialize()
{
  return this.Serialize(null);
}
public string Serialize(JsonSerializerOptions options = null) 
{
  return JsonSerializer.Serialize(this, options);
}
public static ${model.type} Deserialize(string json)
{
  var deserializeOptions = new JsonSerializerOptions();
  deserializeOptions.Converters.Add(new ${model.name}Converter());
  return JsonSerializer.Deserialize<${model.type}>(json, deserializeOptions);
}"""
            "${args.content}\n${args.renderer.indent(supportFunctions)}"
        },
        self = PresetHook { args ->
            val renderer = args.renderer
            val model = args.model
            renderer.dependencyManager.addDependency("using System.Text.Json;")
            renderer.dependencyManager.addDependency("using System.Text.Json.Serialization;")
            renderer.dependencyManager.addDependency("using System.Text.RegularExpressions;")
            val deserialize = renderDeserialize(renderer, model)
            val serialize = renderSerialize(renderer, model)
            "[JsonConverter(typeof(${model.name}Converter))]\n${args.content}\n\n" +
                "internal class ${model.name}Converter : JsonConverter<${model.name}>\n{\n" +
                "${renderer.indent(deserialize)}\n${renderer.indent(serialize)}\n\n}\n"
        },
    ),
    enumPreset = CSharpEnumPreset(
        self = PresetHook { args ->
            args.renderer.dependencyManager.addDependency("using System.Text.Json;")
            renderDynamicValueConverter(args.content)
        },
    ),
)
