package com.asyncapi.kmp.modelina

import com.asyncapi.kmp.modelina.generators.Indentation
import com.asyncapi.kmp.modelina.generators.cplusplus.CplusplusClassPreset
import com.asyncapi.kmp.modelina.generators.cplusplus.CplusplusEnumKeyConstraints
import com.asyncapi.kmp.modelina.generators.cplusplus.CplusplusEnumPreset
import com.asyncapi.kmp.modelina.generators.cplusplus.CplusplusModelNameConstraints
import com.asyncapi.kmp.modelina.generators.cplusplus.CplusplusOptions
import com.asyncapi.kmp.modelina.generators.cplusplus.CplusplusPreset
import com.asyncapi.kmp.modelina.generators.cplusplus.CplusplusPropertyKeyConstraints
import com.asyncapi.kmp.modelina.generators.csharp.CSharpClassPreset
import com.asyncapi.kmp.modelina.generators.csharp.CSharpCommonPresetOptions
import com.asyncapi.kmp.modelina.generators.csharp.CSharpEnumKeyConstraints
import com.asyncapi.kmp.modelina.generators.csharp.CSharpEnumPreset
import com.asyncapi.kmp.modelina.generators.csharp.CSharpModelNameConstraints
import com.asyncapi.kmp.modelina.generators.csharp.CSharpOptions
import com.asyncapi.kmp.modelina.generators.csharp.CSharpPreset
import com.asyncapi.kmp.modelina.generators.csharp.CSharpPropertyKeyConstraints
import com.asyncapi.kmp.modelina.generators.csharp.CSharpRecordPreset
import com.asyncapi.kmp.modelina.generators.dart.DartClassPreset
import com.asyncapi.kmp.modelina.generators.dart.DartEnumKeyConstraints
import com.asyncapi.kmp.modelina.generators.dart.DartEnumPreset
import com.asyncapi.kmp.modelina.generators.dart.DartModelNameConstraints
import com.asyncapi.kmp.modelina.generators.dart.DartOptions
import com.asyncapi.kmp.modelina.generators.dart.DartPreset
import com.asyncapi.kmp.modelina.generators.dart.DartPropertyKeyConstraints
import com.asyncapi.kmp.modelina.generators.go.GoEnumKeyConstraints
import com.asyncapi.kmp.modelina.generators.go.GoEnumPreset
import com.asyncapi.kmp.modelina.generators.go.GoModelNameConstraints
import com.asyncapi.kmp.modelina.generators.go.GoOptions
import com.asyncapi.kmp.modelina.generators.go.GoPreset
import com.asyncapi.kmp.modelina.generators.go.GoPropertyKeyConstraints
import com.asyncapi.kmp.modelina.generators.go.GoStructPreset
import com.asyncapi.kmp.modelina.generators.go.GoUnionPreset
import com.asyncapi.kmp.modelina.generators.java.JavaClassPreset
import com.asyncapi.kmp.modelina.generators.java.JavaCommonPresetOptions
import com.asyncapi.kmp.modelina.generators.java.JavaEnumKeyConstraints
import com.asyncapi.kmp.modelina.generators.java.JavaEnumPreset
import com.asyncapi.kmp.modelina.generators.java.JavaModelNameConstraints
import com.asyncapi.kmp.modelina.generators.java.JavaOptions
import com.asyncapi.kmp.modelina.generators.java.JavaPreset
import com.asyncapi.kmp.modelina.generators.java.JavaPropertyKeyConstraints
import com.asyncapi.kmp.modelina.generators.java.JavaRecordPreset
import com.asyncapi.kmp.modelina.generators.java.JavaUnionPreset
import com.asyncapi.kmp.modelina.generators.javascript.JavaScriptOptions
import com.asyncapi.kmp.modelina.generators.javascript.JsClassPreset
import com.asyncapi.kmp.modelina.generators.javascript.JsCommonPresetOptions
import com.asyncapi.kmp.modelina.generators.javascript.JsModelNameConstraints
import com.asyncapi.kmp.modelina.generators.javascript.JsPropertyKeyConstraints
import com.asyncapi.kmp.modelina.generators.kotlin.KotlinClassPreset
import com.asyncapi.kmp.modelina.generators.kotlin.KotlinEnumKeyConstraints
import com.asyncapi.kmp.modelina.generators.kotlin.KotlinEnumPreset
import com.asyncapi.kmp.modelina.generators.kotlin.KotlinModelNameConstraints
import com.asyncapi.kmp.modelina.generators.kotlin.KotlinOptions
import com.asyncapi.kmp.modelina.generators.kotlin.KotlinPreset
import com.asyncapi.kmp.modelina.generators.kotlin.KotlinPropertyKeyConstraints
import com.asyncapi.kmp.modelina.generators.php.PhpClassPreset
import com.asyncapi.kmp.modelina.generators.php.PhpCompleteModelOptions
import com.asyncapi.kmp.modelina.generators.php.PhpEnumKeyConstraints
import com.asyncapi.kmp.modelina.generators.php.PhpEnumPreset
import com.asyncapi.kmp.modelina.generators.php.PhpModelNameConstraints
import com.asyncapi.kmp.modelina.generators.php.PhpOptions
import com.asyncapi.kmp.modelina.generators.php.PhpPreset
import com.asyncapi.kmp.modelina.generators.php.PhpPropertyKeyConstraints
import com.asyncapi.kmp.modelina.generators.python.PythonClassPreset
import com.asyncapi.kmp.modelina.generators.python.PythonEnumKeyConstraints
import com.asyncapi.kmp.modelina.generators.python.PythonEnumPreset
import com.asyncapi.kmp.modelina.generators.python.PythonModelNameConstraints
import com.asyncapi.kmp.modelina.generators.python.PythonOptions
import com.asyncapi.kmp.modelina.generators.python.PythonPreset
import com.asyncapi.kmp.modelina.generators.python.PythonPropertyKeyConstraints
import com.asyncapi.kmp.modelina.generators.rust.RustCommonPresetOptions
import com.asyncapi.kmp.modelina.generators.rust.RustCompleteModelOptions
import com.asyncapi.kmp.modelina.generators.rust.RustEnumKeyConstraints
import com.asyncapi.kmp.modelina.generators.rust.RustEnumPreset
import com.asyncapi.kmp.modelina.generators.rust.RustModelNameConstraints
import com.asyncapi.kmp.modelina.generators.rust.RustOptions
import com.asyncapi.kmp.modelina.generators.rust.RustPackageOptions
import com.asyncapi.kmp.modelina.generators.rust.RustPackagePreset
import com.asyncapi.kmp.modelina.generators.rust.RustPreset
import com.asyncapi.kmp.modelina.generators.rust.RustPropertyKeyConstraints
import com.asyncapi.kmp.modelina.generators.rust.RustStructPreset
import com.asyncapi.kmp.modelina.generators.rust.RustTuplePreset
import com.asyncapi.kmp.modelina.generators.rust.RustUnionPreset
import com.asyncapi.kmp.modelina.generators.scala.ScalaClassPreset
import com.asyncapi.kmp.modelina.generators.scala.ScalaEnumKeyConstraints
import com.asyncapi.kmp.modelina.generators.scala.ScalaEnumPreset
import com.asyncapi.kmp.modelina.generators.scala.ScalaModelNameConstraints
import com.asyncapi.kmp.modelina.generators.scala.ScalaOptions
import com.asyncapi.kmp.modelina.generators.scala.ScalaPreset
import com.asyncapi.kmp.modelina.generators.scala.ScalaPropertyKeyConstraints
import com.asyncapi.kmp.modelina.generators.typescript.TsClassPreset
import com.asyncapi.kmp.modelina.generators.typescript.TsCommonPresetOptions
import com.asyncapi.kmp.modelina.generators.typescript.TsEnumKeyConstraints
import com.asyncapi.kmp.modelina.generators.typescript.TsEnumPreset
import com.asyncapi.kmp.modelina.generators.typescript.TsInterfacePreset
import com.asyncapi.kmp.modelina.generators.typescript.TsModelNameConstraints
import com.asyncapi.kmp.modelina.generators.typescript.TsPropertyKeyConstraints
import com.asyncapi.kmp.modelina.generators.typescript.TsTypePreset
import com.asyncapi.kmp.modelina.generators.typescript.TypeScriptOptions
import com.asyncapi.kmp.modelina.generators.typescript.TypeScriptPreset
import com.asyncapi.kmp.modelina.metamodel.JsonSchemaOptions
import com.asyncapi.kmp.modelina.metamodel.ProcessorOptions
import com.asyncapi.kmp.modelina.util.ReplaceSpecialCharactersOptions
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Java builders (M6.016): `builder().build()` equals the Kotlin defaults (catches default drift) and `toBuilder()`
 * round-trips, for every class with a builder.
 */
class BuildersTest {
    /**
     * Default lambdas (constraint steps) are fresh instances per constructor call on JS, so equal data classes holding
     * them may differ by identity: fall back to the rendering (JS renders functions by source).
     */
    private fun <T> assertSameDefaults(expected: T, actual: T, name: String) {
        if (expected != actual) assertEquals(expected.toString(), actual.toString(), name)
    }

    private fun <T> assertRoundTrip(value: T, toBuilt: (T) -> T, name: String) {
        assertEquals(value, toBuilt(value), name)
    }

    @Test
    fun `builder defaults equal constructor defaults`() {
        assertSameDefaults(Indentation(), Indentation.builder().build(), "Indentation")
        assertSameDefaults(CplusplusClassPreset(), CplusplusClassPreset.builder().build(), "CplusplusClassPreset")
        assertSameDefaults(CplusplusEnumKeyConstraints(), CplusplusEnumKeyConstraints.builder().build(), "CplusplusEnumKeyConstraints")
        assertSameDefaults(CplusplusEnumPreset(), CplusplusEnumPreset.builder().build(), "CplusplusEnumPreset")
        assertSameDefaults(CplusplusModelNameConstraints(), CplusplusModelNameConstraints.builder().build(), "CplusplusModelNameConstraints")
        assertSameDefaults(CplusplusOptions(), CplusplusOptions.builder().build(), "CplusplusOptions")
        assertSameDefaults(CplusplusPreset(), CplusplusPreset.builder().build(), "CplusplusPreset")
        assertSameDefaults(CplusplusPropertyKeyConstraints(), CplusplusPropertyKeyConstraints.builder().build(), "CplusplusPropertyKeyConstraints")
        assertSameDefaults(CSharpClassPreset(), CSharpClassPreset.builder().build(), "CSharpClassPreset")
        assertSameDefaults(CSharpCommonPresetOptions(), CSharpCommonPresetOptions.builder().build(), "CSharpCommonPresetOptions")
        assertSameDefaults(CSharpEnumKeyConstraints(), CSharpEnumKeyConstraints.builder().build(), "CSharpEnumKeyConstraints")
        assertSameDefaults(CSharpEnumPreset(), CSharpEnumPreset.builder().build(), "CSharpEnumPreset")
        assertSameDefaults(CSharpModelNameConstraints(), CSharpModelNameConstraints.builder().build(), "CSharpModelNameConstraints")
        assertSameDefaults(CSharpOptions(), CSharpOptions.builder().build(), "CSharpOptions")
        assertSameDefaults(CSharpPreset(), CSharpPreset.builder().build(), "CSharpPreset")
        assertSameDefaults(CSharpPropertyKeyConstraints(), CSharpPropertyKeyConstraints.builder().build(), "CSharpPropertyKeyConstraints")
        assertSameDefaults(CSharpRecordPreset(), CSharpRecordPreset.builder().build(), "CSharpRecordPreset")
        assertSameDefaults(DartClassPreset(), DartClassPreset.builder().build(), "DartClassPreset")
        assertSameDefaults(DartEnumKeyConstraints(), DartEnumKeyConstraints.builder().build(), "DartEnumKeyConstraints")
        assertSameDefaults(DartEnumPreset(), DartEnumPreset.builder().build(), "DartEnumPreset")
        assertSameDefaults(DartModelNameConstraints(), DartModelNameConstraints.builder().build(), "DartModelNameConstraints")
        assertSameDefaults(DartOptions(), DartOptions.builder().build(), "DartOptions")
        assertSameDefaults(DartPreset(), DartPreset.builder().build(), "DartPreset")
        assertSameDefaults(DartPropertyKeyConstraints(), DartPropertyKeyConstraints.builder().build(), "DartPropertyKeyConstraints")
        assertSameDefaults(GoEnumKeyConstraints(), GoEnumKeyConstraints.builder().build(), "GoEnumKeyConstraints")
        assertSameDefaults(GoEnumPreset(), GoEnumPreset.builder().build(), "GoEnumPreset")
        assertSameDefaults(GoModelNameConstraints(), GoModelNameConstraints.builder().build(), "GoModelNameConstraints")
        assertSameDefaults(GoOptions(), GoOptions.builder().build(), "GoOptions")
        assertSameDefaults(GoPreset(), GoPreset.builder().build(), "GoPreset")
        assertSameDefaults(GoPropertyKeyConstraints(), GoPropertyKeyConstraints.builder().build(), "GoPropertyKeyConstraints")
        assertSameDefaults(GoStructPreset(), GoStructPreset.builder().build(), "GoStructPreset")
        assertSameDefaults(GoUnionPreset(), GoUnionPreset.builder().build(), "GoUnionPreset")
        assertSameDefaults(JavaClassPreset(), JavaClassPreset.builder().build(), "JavaClassPreset")
        assertSameDefaults(JavaCommonPresetOptions(), JavaCommonPresetOptions.builder().build(), "JavaCommonPresetOptions")
        assertSameDefaults(JavaEnumKeyConstraints(), JavaEnumKeyConstraints.builder().build(), "JavaEnumKeyConstraints")
        assertSameDefaults(JavaEnumPreset(), JavaEnumPreset.builder().build(), "JavaEnumPreset")
        assertSameDefaults(JavaModelNameConstraints(), JavaModelNameConstraints.builder().build(), "JavaModelNameConstraints")
        assertSameDefaults(JavaOptions(), JavaOptions.builder().build(), "JavaOptions")
        assertSameDefaults(JavaPreset(), JavaPreset.builder().build(), "JavaPreset")
        assertSameDefaults(JavaPropertyKeyConstraints(), JavaPropertyKeyConstraints.builder().build(), "JavaPropertyKeyConstraints")
        assertSameDefaults(JavaRecordPreset(), JavaRecordPreset.builder().build(), "JavaRecordPreset")
        assertSameDefaults(JavaUnionPreset(), JavaUnionPreset.builder().build(), "JavaUnionPreset")
        assertSameDefaults(JavaScriptOptions(), JavaScriptOptions.builder().build(), "JavaScriptOptions")
        assertSameDefaults(JsClassPreset(), JsClassPreset.builder().build(), "JsClassPreset")
        assertSameDefaults(JsCommonPresetOptions(), JsCommonPresetOptions.builder().build(), "JsCommonPresetOptions")
        assertSameDefaults(JsModelNameConstraints(), JsModelNameConstraints.builder().build(), "JsModelNameConstraints")
        assertSameDefaults(JsPropertyKeyConstraints(), JsPropertyKeyConstraints.builder().build(), "JsPropertyKeyConstraints")
        assertSameDefaults(KotlinClassPreset(), KotlinClassPreset.builder().build(), "KotlinClassPreset")
        assertSameDefaults(KotlinEnumKeyConstraints(), KotlinEnumKeyConstraints.builder().build(), "KotlinEnumKeyConstraints")
        assertSameDefaults(KotlinEnumPreset(), KotlinEnumPreset.builder().build(), "KotlinEnumPreset")
        assertSameDefaults(KotlinModelNameConstraints(), KotlinModelNameConstraints.builder().build(), "KotlinModelNameConstraints")
        assertSameDefaults(KotlinOptions(), KotlinOptions.builder().build(), "KotlinOptions")
        assertSameDefaults(KotlinPreset(), KotlinPreset.builder().build(), "KotlinPreset")
        assertSameDefaults(KotlinPropertyKeyConstraints(), KotlinPropertyKeyConstraints.builder().build(), "KotlinPropertyKeyConstraints")
        assertSameDefaults(PhpClassPreset(), PhpClassPreset.builder().build(), "PhpClassPreset")
        assertSameDefaults(PhpCompleteModelOptions(), PhpCompleteModelOptions.builder().build(), "PhpCompleteModelOptions")
        assertSameDefaults(PhpEnumKeyConstraints(), PhpEnumKeyConstraints.builder().build(), "PhpEnumKeyConstraints")
        assertSameDefaults(PhpEnumPreset(), PhpEnumPreset.builder().build(), "PhpEnumPreset")
        assertSameDefaults(PhpModelNameConstraints(), PhpModelNameConstraints.builder().build(), "PhpModelNameConstraints")
        assertSameDefaults(PhpOptions(), PhpOptions.builder().build(), "PhpOptions")
        assertSameDefaults(PhpPreset(), PhpPreset.builder().build(), "PhpPreset")
        assertSameDefaults(PhpPropertyKeyConstraints(), PhpPropertyKeyConstraints.builder().build(), "PhpPropertyKeyConstraints")
        assertSameDefaults(PythonClassPreset(), PythonClassPreset.builder().build(), "PythonClassPreset")
        assertSameDefaults(PythonEnumKeyConstraints(), PythonEnumKeyConstraints.builder().build(), "PythonEnumKeyConstraints")
        assertSameDefaults(PythonEnumPreset(), PythonEnumPreset.builder().build(), "PythonEnumPreset")
        assertSameDefaults(PythonModelNameConstraints(), PythonModelNameConstraints.builder().build(), "PythonModelNameConstraints")
        assertSameDefaults(PythonOptions(), PythonOptions.builder().build(), "PythonOptions")
        assertSameDefaults(PythonPreset(), PythonPreset.builder().build(), "PythonPreset")
        assertSameDefaults(PythonPropertyKeyConstraints(), PythonPropertyKeyConstraints.builder().build(), "PythonPropertyKeyConstraints")
        assertSameDefaults(RustCommonPresetOptions(), RustCommonPresetOptions.builder().build(), "RustCommonPresetOptions")
        assertSameDefaults(RustCompleteModelOptions(), RustCompleteModelOptions.builder().build(), "RustCompleteModelOptions")
        assertSameDefaults(RustEnumKeyConstraints(), RustEnumKeyConstraints.builder().build(), "RustEnumKeyConstraints")
        assertSameDefaults(RustEnumPreset(), RustEnumPreset.builder().build(), "RustEnumPreset")
        assertSameDefaults(RustModelNameConstraints(), RustModelNameConstraints.builder().build(), "RustModelNameConstraints")
        assertSameDefaults(RustOptions(), RustOptions.builder().build(), "RustOptions")
        assertSameDefaults(RustPackageOptions(), RustPackageOptions.builder().build(), "RustPackageOptions")
        assertSameDefaults(RustPackagePreset(), RustPackagePreset.builder().build(), "RustPackagePreset")
        assertSameDefaults(RustPreset(), RustPreset.builder().build(), "RustPreset")
        assertSameDefaults(RustPropertyKeyConstraints(), RustPropertyKeyConstraints.builder().build(), "RustPropertyKeyConstraints")
        assertSameDefaults(RustStructPreset(), RustStructPreset.builder().build(), "RustStructPreset")
        assertSameDefaults(RustTuplePreset(), RustTuplePreset.builder().build(), "RustTuplePreset")
        assertSameDefaults(RustUnionPreset(), RustUnionPreset.builder().build(), "RustUnionPreset")
        assertSameDefaults(ScalaClassPreset(), ScalaClassPreset.builder().build(), "ScalaClassPreset")
        assertSameDefaults(ScalaEnumKeyConstraints(), ScalaEnumKeyConstraints.builder().build(), "ScalaEnumKeyConstraints")
        assertSameDefaults(ScalaEnumPreset(), ScalaEnumPreset.builder().build(), "ScalaEnumPreset")
        assertSameDefaults(ScalaModelNameConstraints(), ScalaModelNameConstraints.builder().build(), "ScalaModelNameConstraints")
        assertSameDefaults(ScalaOptions(), ScalaOptions.builder().build(), "ScalaOptions")
        assertSameDefaults(ScalaPreset(), ScalaPreset.builder().build(), "ScalaPreset")
        assertSameDefaults(ScalaPropertyKeyConstraints(), ScalaPropertyKeyConstraints.builder().build(), "ScalaPropertyKeyConstraints")
        assertSameDefaults(TsClassPreset(), TsClassPreset.builder().build(), "TsClassPreset")
        assertSameDefaults(TsCommonPresetOptions(), TsCommonPresetOptions.builder().build(), "TsCommonPresetOptions")
        assertSameDefaults(TsEnumKeyConstraints(), TsEnumKeyConstraints.builder().build(), "TsEnumKeyConstraints")
        assertSameDefaults(TsEnumPreset(), TsEnumPreset.builder().build(), "TsEnumPreset")
        assertSameDefaults(TsInterfacePreset(), TsInterfacePreset.builder().build(), "TsInterfacePreset")
        assertSameDefaults(TsModelNameConstraints(), TsModelNameConstraints.builder().build(), "TsModelNameConstraints")
        assertSameDefaults(TsPropertyKeyConstraints(), TsPropertyKeyConstraints.builder().build(), "TsPropertyKeyConstraints")
        assertSameDefaults(TsTypePreset(), TsTypePreset.builder().build(), "TsTypePreset")
        assertSameDefaults(TypeScriptOptions(), TypeScriptOptions.builder().build(), "TypeScriptOptions")
        assertSameDefaults(TypeScriptPreset(), TypeScriptPreset.builder().build(), "TypeScriptPreset")
        assertSameDefaults(JsonSchemaOptions(), JsonSchemaOptions.builder().build(), "JsonSchemaOptions")
        assertSameDefaults(ProcessorOptions(), ProcessorOptions.builder().build(), "ProcessorOptions")
        assertSameDefaults(ReplaceSpecialCharactersOptions(), ReplaceSpecialCharactersOptions.builder().build(), "ReplaceSpecialCharactersOptions")
    }

    @Test
    fun `toBuilder round-trips`() {
        assertRoundTrip(Indentation(), { it.toBuilder().build() }, "Indentation")
        assertRoundTrip(CplusplusClassPreset(), { it.toBuilder().build() }, "CplusplusClassPreset")
        assertRoundTrip(CplusplusEnumKeyConstraints(), { it.toBuilder().build() }, "CplusplusEnumKeyConstraints")
        assertRoundTrip(CplusplusEnumPreset(), { it.toBuilder().build() }, "CplusplusEnumPreset")
        assertRoundTrip(CplusplusModelNameConstraints(), { it.toBuilder().build() }, "CplusplusModelNameConstraints")
        assertRoundTrip(CplusplusOptions(), { it.toBuilder().build() }, "CplusplusOptions")
        assertRoundTrip(CplusplusPreset(), { it.toBuilder().build() }, "CplusplusPreset")
        assertRoundTrip(CplusplusPropertyKeyConstraints(), { it.toBuilder().build() }, "CplusplusPropertyKeyConstraints")
        assertRoundTrip(CSharpClassPreset(), { it.toBuilder().build() }, "CSharpClassPreset")
        assertRoundTrip(CSharpCommonPresetOptions(), { it.toBuilder().build() }, "CSharpCommonPresetOptions")
        assertRoundTrip(CSharpEnumKeyConstraints(), { it.toBuilder().build() }, "CSharpEnumKeyConstraints")
        assertRoundTrip(CSharpEnumPreset(), { it.toBuilder().build() }, "CSharpEnumPreset")
        assertRoundTrip(CSharpModelNameConstraints(), { it.toBuilder().build() }, "CSharpModelNameConstraints")
        assertRoundTrip(CSharpOptions(), { it.toBuilder().build() }, "CSharpOptions")
        assertRoundTrip(CSharpPreset(), { it.toBuilder().build() }, "CSharpPreset")
        assertRoundTrip(CSharpPropertyKeyConstraints(), { it.toBuilder().build() }, "CSharpPropertyKeyConstraints")
        assertRoundTrip(CSharpRecordPreset(), { it.toBuilder().build() }, "CSharpRecordPreset")
        assertRoundTrip(DartClassPreset(), { it.toBuilder().build() }, "DartClassPreset")
        assertRoundTrip(DartEnumKeyConstraints(), { it.toBuilder().build() }, "DartEnumKeyConstraints")
        assertRoundTrip(DartEnumPreset(), { it.toBuilder().build() }, "DartEnumPreset")
        assertRoundTrip(DartModelNameConstraints(), { it.toBuilder().build() }, "DartModelNameConstraints")
        assertRoundTrip(DartOptions(), { it.toBuilder().build() }, "DartOptions")
        assertRoundTrip(DartPreset(), { it.toBuilder().build() }, "DartPreset")
        assertRoundTrip(DartPropertyKeyConstraints(), { it.toBuilder().build() }, "DartPropertyKeyConstraints")
        assertRoundTrip(GoEnumKeyConstraints(), { it.toBuilder().build() }, "GoEnumKeyConstraints")
        assertRoundTrip(GoEnumPreset(), { it.toBuilder().build() }, "GoEnumPreset")
        assertRoundTrip(GoModelNameConstraints(), { it.toBuilder().build() }, "GoModelNameConstraints")
        assertRoundTrip(GoOptions(), { it.toBuilder().build() }, "GoOptions")
        assertRoundTrip(GoPreset(), { it.toBuilder().build() }, "GoPreset")
        assertRoundTrip(GoPropertyKeyConstraints(), { it.toBuilder().build() }, "GoPropertyKeyConstraints")
        assertRoundTrip(GoStructPreset(), { it.toBuilder().build() }, "GoStructPreset")
        assertRoundTrip(GoUnionPreset(), { it.toBuilder().build() }, "GoUnionPreset")
        assertRoundTrip(JavaClassPreset(), { it.toBuilder().build() }, "JavaClassPreset")
        assertRoundTrip(JavaCommonPresetOptions(), { it.toBuilder().build() }, "JavaCommonPresetOptions")
        assertRoundTrip(JavaEnumKeyConstraints(), { it.toBuilder().build() }, "JavaEnumKeyConstraints")
        assertRoundTrip(JavaEnumPreset(), { it.toBuilder().build() }, "JavaEnumPreset")
        assertRoundTrip(JavaModelNameConstraints(), { it.toBuilder().build() }, "JavaModelNameConstraints")
        assertRoundTrip(JavaOptions(), { it.toBuilder().build() }, "JavaOptions")
        assertRoundTrip(JavaPreset(), { it.toBuilder().build() }, "JavaPreset")
        assertRoundTrip(JavaPropertyKeyConstraints(), { it.toBuilder().build() }, "JavaPropertyKeyConstraints")
        assertRoundTrip(JavaRecordPreset(), { it.toBuilder().build() }, "JavaRecordPreset")
        assertRoundTrip(JavaUnionPreset(), { it.toBuilder().build() }, "JavaUnionPreset")
        assertRoundTrip(JavaScriptOptions(), { it.toBuilder().build() }, "JavaScriptOptions")
        assertRoundTrip(JsClassPreset(), { it.toBuilder().build() }, "JsClassPreset")
        assertRoundTrip(JsCommonPresetOptions(), { it.toBuilder().build() }, "JsCommonPresetOptions")
        assertRoundTrip(JsModelNameConstraints(), { it.toBuilder().build() }, "JsModelNameConstraints")
        assertRoundTrip(JsPropertyKeyConstraints(), { it.toBuilder().build() }, "JsPropertyKeyConstraints")
        assertRoundTrip(KotlinClassPreset(), { it.toBuilder().build() }, "KotlinClassPreset")
        assertRoundTrip(KotlinEnumKeyConstraints(), { it.toBuilder().build() }, "KotlinEnumKeyConstraints")
        assertRoundTrip(KotlinEnumPreset(), { it.toBuilder().build() }, "KotlinEnumPreset")
        assertRoundTrip(KotlinModelNameConstraints(), { it.toBuilder().build() }, "KotlinModelNameConstraints")
        assertRoundTrip(KotlinOptions(), { it.toBuilder().build() }, "KotlinOptions")
        assertRoundTrip(KotlinPreset(), { it.toBuilder().build() }, "KotlinPreset")
        assertRoundTrip(KotlinPropertyKeyConstraints(), { it.toBuilder().build() }, "KotlinPropertyKeyConstraints")
        assertRoundTrip(PhpClassPreset(), { it.toBuilder().build() }, "PhpClassPreset")
        assertRoundTrip(PhpCompleteModelOptions(), { it.toBuilder().build() }, "PhpCompleteModelOptions")
        assertRoundTrip(PhpEnumKeyConstraints(), { it.toBuilder().build() }, "PhpEnumKeyConstraints")
        assertRoundTrip(PhpEnumPreset(), { it.toBuilder().build() }, "PhpEnumPreset")
        assertRoundTrip(PhpModelNameConstraints(), { it.toBuilder().build() }, "PhpModelNameConstraints")
        assertRoundTrip(PhpOptions(), { it.toBuilder().build() }, "PhpOptions")
        assertRoundTrip(PhpPreset(), { it.toBuilder().build() }, "PhpPreset")
        assertRoundTrip(PhpPropertyKeyConstraints(), { it.toBuilder().build() }, "PhpPropertyKeyConstraints")
        assertRoundTrip(PythonClassPreset(), { it.toBuilder().build() }, "PythonClassPreset")
        assertRoundTrip(PythonEnumKeyConstraints(), { it.toBuilder().build() }, "PythonEnumKeyConstraints")
        assertRoundTrip(PythonEnumPreset(), { it.toBuilder().build() }, "PythonEnumPreset")
        assertRoundTrip(PythonModelNameConstraints(), { it.toBuilder().build() }, "PythonModelNameConstraints")
        assertRoundTrip(PythonOptions(), { it.toBuilder().build() }, "PythonOptions")
        assertRoundTrip(PythonPreset(), { it.toBuilder().build() }, "PythonPreset")
        assertRoundTrip(PythonPropertyKeyConstraints(), { it.toBuilder().build() }, "PythonPropertyKeyConstraints")
        assertRoundTrip(RustCommonPresetOptions(), { it.toBuilder().build() }, "RustCommonPresetOptions")
        assertRoundTrip(RustCompleteModelOptions(), { it.toBuilder().build() }, "RustCompleteModelOptions")
        assertRoundTrip(RustEnumKeyConstraints(), { it.toBuilder().build() }, "RustEnumKeyConstraints")
        assertRoundTrip(RustEnumPreset(), { it.toBuilder().build() }, "RustEnumPreset")
        assertRoundTrip(RustModelNameConstraints(), { it.toBuilder().build() }, "RustModelNameConstraints")
        assertRoundTrip(RustOptions(), { it.toBuilder().build() }, "RustOptions")
        assertRoundTrip(RustPackageOptions(), { it.toBuilder().build() }, "RustPackageOptions")
        assertRoundTrip(RustPackagePreset(), { it.toBuilder().build() }, "RustPackagePreset")
        assertRoundTrip(RustPreset(), { it.toBuilder().build() }, "RustPreset")
        assertRoundTrip(RustPropertyKeyConstraints(), { it.toBuilder().build() }, "RustPropertyKeyConstraints")
        assertRoundTrip(RustStructPreset(), { it.toBuilder().build() }, "RustStructPreset")
        assertRoundTrip(RustTuplePreset(), { it.toBuilder().build() }, "RustTuplePreset")
        assertRoundTrip(RustUnionPreset(), { it.toBuilder().build() }, "RustUnionPreset")
        assertRoundTrip(ScalaClassPreset(), { it.toBuilder().build() }, "ScalaClassPreset")
        assertRoundTrip(ScalaEnumKeyConstraints(), { it.toBuilder().build() }, "ScalaEnumKeyConstraints")
        assertRoundTrip(ScalaEnumPreset(), { it.toBuilder().build() }, "ScalaEnumPreset")
        assertRoundTrip(ScalaModelNameConstraints(), { it.toBuilder().build() }, "ScalaModelNameConstraints")
        assertRoundTrip(ScalaOptions(), { it.toBuilder().build() }, "ScalaOptions")
        assertRoundTrip(ScalaPreset(), { it.toBuilder().build() }, "ScalaPreset")
        assertRoundTrip(ScalaPropertyKeyConstraints(), { it.toBuilder().build() }, "ScalaPropertyKeyConstraints")
        assertRoundTrip(TsClassPreset(), { it.toBuilder().build() }, "TsClassPreset")
        assertRoundTrip(TsCommonPresetOptions(), { it.toBuilder().build() }, "TsCommonPresetOptions")
        assertRoundTrip(TsEnumKeyConstraints(), { it.toBuilder().build() }, "TsEnumKeyConstraints")
        assertRoundTrip(TsEnumPreset(), { it.toBuilder().build() }, "TsEnumPreset")
        assertRoundTrip(TsInterfacePreset(), { it.toBuilder().build() }, "TsInterfacePreset")
        assertRoundTrip(TsModelNameConstraints(), { it.toBuilder().build() }, "TsModelNameConstraints")
        assertRoundTrip(TsPropertyKeyConstraints(), { it.toBuilder().build() }, "TsPropertyKeyConstraints")
        assertRoundTrip(TsTypePreset(), { it.toBuilder().build() }, "TsTypePreset")
        assertRoundTrip(TypeScriptOptions(), { it.toBuilder().build() }, "TypeScriptOptions")
        assertRoundTrip(TypeScriptPreset(), { it.toBuilder().build() }, "TypeScriptPreset")
        assertRoundTrip(JsonSchemaOptions(), { it.toBuilder().build() }, "JsonSchemaOptions")
        assertRoundTrip(ProcessorOptions(), { it.toBuilder().build() }, "ProcessorOptions")
        assertRoundTrip(ReplaceSpecialCharactersOptions(), { it.toBuilder().build() }, "ReplaceSpecialCharactersOptions")
    }
}
