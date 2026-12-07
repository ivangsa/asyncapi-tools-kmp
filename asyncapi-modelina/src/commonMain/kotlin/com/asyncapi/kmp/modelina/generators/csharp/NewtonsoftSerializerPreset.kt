@file:JvmName("CSharpPresets")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.csharp

import com.asyncapi.kmp.modelina.jscompat.pascalCase
import com.asyncapi.kmp.modelina.metamodel.ConstrainedDictionaryModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.render.PresetHook
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName
import kotlin.jvm.JvmOverloads

// Upstream: src/generators/csharp/presets/NewtonsoftSerializerPreset.ts (`CSHARP_NEWTONSOFT_SERIALIZER_PRESET` +
// options -> factory, D21). Upstream types the preset options as `CSharpOptions` but reads only `enforceRequired`.

/**
 * @property enforceRequired deserialization throws `JsonSerializationException` when a required property is missing
 */
public data class CSharpNewtonsoftSerializerPresetOptions @JvmOverloads constructor(
    val enforceRequired: Boolean = false,
)

/** Render `serialize` function based on model. */
private fun renderSerialize(model: ConstrainedObjectModel): String {
    val corePropsWrite = model.properties.values
        .filter { !isUnwrappedDictionary(it.property) }
        .map { prop ->
            val propertyAccessor = pascalCase(prop.propertyName)
            val toJson = if (isEnumReference(prop.property)) {
                val name = prop.property.name
                """var enumValue = ${name}Extensions.GetValue(($name)value.$propertyAccessor);
var stringEnumValue = enumValue.ToString();
// C# converts booleans to uppercase True and False, which newtonsoft cannot understand
var jsonStringCompliant = stringEnumValue == "True" || stringEnumValue == "False" ? stringEnumValue.ToLower() : stringEnumValue;
jo.Add("${prop.unconstrainedPropertyName}", JToken.FromObject(jsonStringCompliant, serializer));"""
            } else {
                "jo.Add(\"${prop.unconstrainedPropertyName}\", JToken.FromObject(value.$propertyAccessor, serializer));"
            }
            "if (value.$propertyAccessor != null)\n{\n  $toJson\n}"
        }
    val unwrapPropsWrite = model.properties.values
        .filter { isUnwrappedDictionary(it.property) }
        .map { prop ->
            val propertyAccessor = pascalCase(prop.propertyName)
            """if (value.$propertyAccessor != null)
  {
  foreach (var unwrapProperty in value.$propertyAccessor)
  {
    var hasProp = jo[unwrapProperty.Key]; 
    if (hasProp != null) continue;
    jo.Add(unwrapProperty.Key, JToken.FromObject(unwrapProperty.Value, serializer));
  }
}"""
        }
    return """public override void WriteJson(JsonWriter writer, ${model.name} value, JsonSerializer serializer)
{
  JObject jo = new JObject();

  ${corePropsWrite.joinToString("\n")}
  ${unwrapPropsWrite.joinToString("\n")}

  jo.WriteTo(writer);
}"""
}

/** Render `deserialize` function based on model. */
private fun renderDeserialize(model: ConstrainedObjectModel, options: CSharpNewtonsoftSerializerPresetOptions): String {
    val unwrapDictionaryProps = model.properties.values.filter { isUnwrappedDictionary(it.property) }
    val coreProps = model.properties.values.filter { !isUnwrappedDictionary(it.property) }

    val corePropsRead = coreProps.map { prop ->
        val propertyAccessor = pascalCase(prop.propertyName)
        val name = prop.unconstrainedPropertyName
        val toValue = if (isEnumReference(prop.property)) {
            val enumName = prop.property.name
            "${enumName}Extensions.To$enumName(jo[\"$name\"].ToString())${if (prop.required) ".Value" else ""}"
        } else {
            "jo[\"$name\"].ToObject<${prop.property.type}>(serializer)"
        }
        if (options.enforceRequired && prop.required) {
            "if(jo[\"$name\"] is null){\n  throw new JsonSerializationException(\"Required property '$name' is missing\");\n}\n" +
                "value.$propertyAccessor = $toValue;\n"
        } else {
            "if(jo[\"$name\"] != null) {\n  value.$propertyAccessor = $toValue;\n}"
        }
    }
    val nonDictionaryPropCheck = coreProps.map { "prop.Name != \"${it.unconstrainedPropertyName}\"" }
    val dictionaryInitializers = unwrapDictionaryProps.map {
        val dictionary = it.property as ConstrainedDictionaryModel
        "value.${pascalCase(it.propertyName)} = new Dictionary<${dictionary.key.type}, ${dictionary.value.type}>();"
    }
    val unwrapDictionaryRead = unwrapDictionaryProps.map {
        val dictionary = it.property as ConstrainedDictionaryModel
        "value.${pascalCase(it.propertyName)}[additionalProperty.Name] = additionalProperty.Value.ToObject<${dictionary.value.type}>(serializer);"
    }
    val additionalPropertiesCode = if (unwrapDictionaryProps.isEmpty()) {
        ""
    } else {
        // upstream interpolates the initializer array: JS `Array.toString` joins with ","
        """var additionalProperties = jo.Properties().Where((prop) => ${nonDictionaryPropCheck.joinToString(" || ")});
  ${dictionaryInitializers.joinToString(",")}

  foreach (var additionalProperty in additionalProperties)
  {
    ${unwrapDictionaryRead.joinToString("\n")}
  }"""
    }
    return """public override ${model.name} ReadJson(JsonReader reader, System.Type objectType, ${model.name} existingValue, bool hasExistingValue, JsonSerializer serializer)
{
  JObject jo = JObject.Load(reader);
  ${model.name} value = new ${model.name}();

  ${corePropsRead.joinToString("\n")}

  $additionalPropertiesCode
  return value;
}"""
}

/** Preset which adds Newtonsoft/JSON.net converters for serializing and deserializing the data models. */
@JvmOverloads
public fun csharpNewtonsoftSerializerPreset(
    options: CSharpNewtonsoftSerializerPresetOptions = CSharpNewtonsoftSerializerPresetOptions(),
): CSharpPreset = CSharpPreset(
    classPreset = CSharpClassPreset(
        // QUIRK Q3 (fixed): the leading blank line of `"\n..."` (no previous content) is kept by `indent`.
        additionalContent = PresetHook { args ->
            args.renderer.indent(
                """${args.content}
public string Serialize()
{
  return JsonConvert.SerializeObject(this);
}
public static ${args.model.name} Deserialize(string json)
{
  return JsonConvert.DeserializeObject<${args.model.name}>(json);
}""",
            )
        },
        self = PresetHook { args ->
            val dependencyManager = args.renderer.dependencyManager
            dependencyManager.addDependency("using Newtonsoft.Json;")
            dependencyManager.addDependency("using Newtonsoft.Json.Linq;")
            dependencyManager.addDependency("using System.Collections.Generic;")
            dependencyManager.addDependency("using System.Linq;")
            val model = args.model
            val deserialize = renderDeserialize(model, options)
            val serialize = renderSerialize(model)
            """[JsonConverter(typeof(${model.name}Converter))]
${args.content}

public class ${model.name}Converter : JsonConverter<${model.name}>
{
  $deserialize
  $serialize

  public override bool CanRead => true;
  public override bool CanWrite => true;
}"""
        },
    ),
)
