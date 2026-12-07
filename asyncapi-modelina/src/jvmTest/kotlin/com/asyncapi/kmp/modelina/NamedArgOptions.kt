package com.asyncapi.kmp.modelina

import com.asyncapi.kmp.modelina.generators.cplusplus.CplusplusOptions
import com.asyncapi.kmp.modelina.generators.csharp.CSharpOptions
import com.asyncapi.kmp.modelina.generators.dart.DartOptions
import com.asyncapi.kmp.modelina.generators.go.GoOptions
import com.asyncapi.kmp.modelina.generators.java.JavaCommonPresetOptions
import com.asyncapi.kmp.modelina.generators.java.JavaOptions
import com.asyncapi.kmp.modelina.generators.javascript.JavaScriptOptions
import com.asyncapi.kmp.modelina.generators.javascript.JsModuleSystem
import com.asyncapi.kmp.modelina.generators.kotlin.KotlinCollectionType
import com.asyncapi.kmp.modelina.generators.kotlin.KotlinOptions
import com.asyncapi.kmp.modelina.generators.php.PhpOptions
import com.asyncapi.kmp.modelina.generators.python.PythonOptions
import com.asyncapi.kmp.modelina.generators.rust.RustCompleteModelOptions
import com.asyncapi.kmp.modelina.generators.rust.RustOptions
import com.asyncapi.kmp.modelina.generators.rust.RustPackageOptions
import com.asyncapi.kmp.modelina.generators.scala.ScalaCollectionType
import com.asyncapi.kmp.modelina.generators.scala.ScalaOptions
import com.asyncapi.kmp.modelina.generators.typescript.TypeScriptOptions
import com.asyncapi.kmp.modelina.metamodel.JsonSchemaOptions
import com.asyncapi.kmp.modelina.metamodel.ProcessorOptions
import com.asyncapi.kmp.modelina.util.ModelLogger

/** Kotlin named-argument versions of the options [JavaApiTest] builds with Java builders (M6.016). */
object NamedArgOptions {
    @JvmStatic fun typescript(): TypeScriptOptions = TypeScriptOptions(rawPropertyNames = true)

    @JvmStatic fun java(): JavaOptions = JavaOptions(useOptionalForNullableProperties = true)

    @JvmStatic fun csharp(): CSharpOptions = CSharpOptions(handleNullable = true)

    @JvmStatic fun go(): GoOptions = GoOptions(unionArrModelName = "Arr")

    @JvmStatic fun kotlin(): KotlinOptions = KotlinOptions(collectionType = KotlinCollectionType.ARRAY)

    @JvmStatic fun scala(): ScalaOptions = ScalaOptions(collectionType = ScalaCollectionType.ARRAY)

    @JvmStatic fun python(logger: ModelLogger): PythonOptions = PythonOptions(logger = logger)

    @JvmStatic fun php(logger: ModelLogger): PhpOptions = PhpOptions(logger = logger)

    @JvmStatic fun dart(logger: ModelLogger): DartOptions = DartOptions(logger = logger)

    @JvmStatic fun javascript(): JavaScriptOptions = JavaScriptOptions(moduleSystem = JsModuleSystem.CJS)

    @JvmStatic fun rust(logger: ModelLogger): RustOptions = RustOptions(logger = logger)

    @JvmStatic fun cplusplus(): CplusplusOptions = CplusplusOptions(namespace = "Ns")

    @JvmStatic fun processorOptions(): ProcessorOptions =
        ProcessorOptions(jsonSchema = JsonSchemaOptions(interpretSingleEnumAsConst = true), avro = true)

    @JvmStatic fun javaCommonPresetOptions(): JavaCommonPresetOptions = JavaCommonPresetOptions(marshalling = true)

    @JvmStatic fun rustCompleteModelOptions(): RustCompleteModelOptions =
        RustCompleteModelOptions(packageOptions = RustPackageOptions(edition = "2021"))
}
