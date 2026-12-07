@file:JvmName("JavaPresets")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.java

import com.asyncapi.kmp.modelina.metamodel.ConstrainedArrayModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.render.PresetHook
import com.asyncapi.kmp.modelina.util.FormatHelpers
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName
import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic

// Upstream: src/generators/java/presets/CommonPreset.ts (`JAVA_COMMON_PRESET` + options -> factory, D21).

/**
 * @property equal add `equals(Object)`
 * @property hashCode add `hashCode()`
 * @property classToString add `toString()`
 * @property marshalling add `marshal()` and static `unmarshal(String)` (org.json)
 */
public data class JavaCommonPresetOptions @JvmOverloads constructor(
    val equal: Boolean = true,
    val hashCode: Boolean = true,
    val classToString: Boolean = true,
    val marshalling: Boolean = false,
) {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: JavaCommonPresetOptions) {
        public fun equal(equal: Boolean): Builder = apply { built = built.copy(equal = equal) }
        public fun hashCode(hashCode: Boolean): Builder = apply { built = built.copy(hashCode = hashCode) }
        public fun classToString(classToString: Boolean): Builder =
            apply { built = built.copy(classToString = classToString) }
        public fun marshalling(marshalling: Boolean): Builder = apply { built = built.copy(marshalling = marshalling) }
        public fun build(): JavaCommonPresetOptions = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(JavaCommonPresetOptions())
    }
}

/** Render `equal` function based on model's properties. */
private fun renderEqual(renderer: JavaClassRenderer, model: ConstrainedObjectModel): String {
    val equalProperties = model.properties.keys.joinToString(" &&\n") { "Objects.equals(this.$it, self.$it)" }
    return """${renderer.renderAnnotation("Override")}
public boolean equals(Object o) {
  if (this == o) {
    return true;
  }
  if (o == null || getClass() != o.getClass()) {
    return false;
  }
  ${model.name} self = (${model.name}) o;
    return ${""}
${if (equalProperties.isNotEmpty()) renderer.indent(equalProperties, 6) else "true"};
}"""
}

/** Render `hashCode` function based on model's properties. */
private fun renderHashCode(renderer: JavaClassRenderer, model: ConstrainedObjectModel): String {
    //Object casting needed because otherwise properties with arrays fails to be compiled.
    val hashProperties = model.properties.keys.joinToString(", ") { "(Object)$it" }
    return """${renderer.renderAnnotation("Override")}
public int hashCode() {
  return Objects.hash($hashProperties);
}"""
}

/** Render `toString` function based on model's properties. */
private fun renderToString(renderer: JavaClassRenderer, model: ConstrainedObjectModel): String {
    val toStringProperties = model.properties.keys.map { """"    $it: " + toIndentedString($it) + "\n" +""" }
    val renderedProperties = if (toStringProperties.isNotEmpty()) renderer.indent(renderer.renderBlock(toStringProperties), 4) else ""
    val comments = renderer.renderComments(
        listOf("Convert the given object to string with each line indented by 4 spaces", "(except the first line)."),
    )
    return """${renderer.renderAnnotation("Override")}
public String toString() {
  return "class ${model.name} {\n" +   ${""}
$renderedProperties
  "}";
}

$comments
private String toIndentedString(Object o) {
  if (o == null) {
    return "null";
  }
  return o.toString().replace("\n", "\n    ");
}"""
}

private fun renderMarshalProperties(model: ConstrainedObjectModel): String = model.properties.keys.joinToString("\n") { propertyName ->
    val modelInstanceVariable = "this.$propertyName"
    """if($modelInstanceVariable != null) {
        propList.add("$propertyName:"+$modelInstanceVariable.toString());
    }"""
}

/** Render `marshal` function based on model's properties. */
private fun renderMarshalling(renderer: JavaClassRenderer, model: ConstrainedObjectModel): String = """public String marshal() {
  List<String> propList = new ArrayList();
  ${renderer.indent(renderMarshalProperties(model))}
  return propList.stream().collect(Collectors.joining(","));
}"""

private fun renderUnmarshalProperties(model: ConstrainedObjectModel): String =
    model.properties.entries.joinToString("\n") { (propertyName, property) ->
        val setterFunction = "set${FormatHelpers.upperFirst(propertyName)}"
        // QUIRK Q70 (fixed): upstream tests the property wrapper (`property instanceof ConstrainedArrayModel`), never
        // true, so arrays got `jsonObject.get<Type[]>(...)`; here the property's model is tested.
        if (property.property is ConstrainedArrayModel) {
            """if(jsonObject.has("$propertyName")) {
        JSONArray jsonArray = jsonObject.getJSONArray("$propertyName");
        String[] $propertyName = new String[jsonArray.length()];
        for(int i = 0; i < jsonArray.length(); i++) {
          $propertyName[i] = jsonArray.getString(i);
        }      ${""}
        result.$setterFunction($propertyName);
      }"""
        } else {
            val getType = "jsonObject.get${FormatHelpers.upperFirst(property.property.type)}"
            """if(jsonObject.has("$propertyName")) {
        result.$setterFunction($getType("$propertyName"));
      }"""
        }
    }

/** Render `unmarshal` function based on model's properties. */
private fun renderUnmarshalling(renderer: JavaClassRenderer, model: ConstrainedObjectModel): String =
    """public static ${model.name} unmarshal(String json) {
  ${model.name} result = new ${model.name}();
  JSONObject jsonObject = new JSONObject(json);
  ${renderer.indent(renderUnmarshalProperties(model))}
  return result;
}"""

/** Preset which adds `equals`, `hashCode`, `toString` (and optionally `marshal`/`unmarshal`) functions to classes. */
@JvmOverloads
public fun javaCommonPreset(options: JavaCommonPresetOptions = JavaCommonPresetOptions()): JavaPreset = JavaPreset(
    classPreset = JavaClassPreset(
        additionalContent = PresetHook { args ->
            val renderer = args.renderer
            val model = args.model
            if (model.options.isExtended) return@PresetHook ""
            if (options.equal || options.hashCode) {
                renderer.dependencyManager.addDependency("import java.util.Objects;")
            }
            if (options.marshalling) {
                renderer.dependencyManager.addDependency("import java.util.stream;")
                renderer.dependencyManager.addDependency("import org.json.JSONObject;")
                renderer.dependencyManager.addDependency("import java.util.Map;")
            }
            val blocks = mutableListOf(args.content)
            if (options.equal) blocks.add(renderEqual(renderer, model))
            if (options.hashCode) blocks.add(renderHashCode(renderer, model))
            if (options.classToString) blocks.add(renderToString(renderer, model))
            if (options.marshalling) {
                blocks.add(renderMarshalling(renderer, model))
                blocks.add(renderUnmarshalling(renderer, model))
            }
            renderer.renderBlock(blocks, 2)
        },
    ),
)
