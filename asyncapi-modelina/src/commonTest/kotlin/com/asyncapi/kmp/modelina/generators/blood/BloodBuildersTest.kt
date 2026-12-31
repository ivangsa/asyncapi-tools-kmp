package com.asyncapi.kmp.modelina.generators.blood

import kotlin.test.Test
import kotlin.test.assertEquals

/** `builder().build()` equals the Kotlin defaults and `toBuilder()` round-trips (as `BuildersTest`). */
class BloodBuildersTest {
    private fun <T> check(name: String, defaults: T, built: T, copy: (T) -> T) {
        // Default lambdas are new instances for each call on JS: compare the text then.
        if (defaults != built) assertEquals(defaults.toString(), built.toString(), name)
        assertEquals(defaults, copy(defaults), name)
    }

    @Test
    fun builders() {
        check("BloodOptions", BloodOptions(), BloodOptions.builder().build()) { it.toBuilder().build() }
        check("BloodCompleteModelOptions", BloodCompleteModelOptions(), BloodCompleteModelOptions.builder().build()) { it.toBuilder().build() }
        check("BloodPreset", BloodPreset(), BloodPreset.builder().build()) { it.toBuilder().build() }
        check("BloodStructPreset", BloodStructPreset(), BloodStructPreset.builder().build()) { it.toBuilder().build() }
        check("BloodEnumPreset", BloodEnumPreset(), BloodEnumPreset.builder().build()) { it.toBuilder().build() }
        check("BloodTuplePreset", BloodTuplePreset(), BloodTuplePreset.builder().build()) { it.toBuilder().build() }
        check("BloodUnionPreset", BloodUnionPreset(), BloodUnionPreset.builder().build()) { it.toBuilder().build() }
        check("BloodModelNameConstraints", BloodModelNameConstraints(), BloodModelNameConstraints.builder().build()) { it.toBuilder().build() }
        check("BloodPropertyKeyConstraints", BloodPropertyKeyConstraints(), BloodPropertyKeyConstraints.builder().build()) { it.toBuilder().build() }
        check("BloodEnumKeyConstraints", BloodEnumKeyConstraints(), BloodEnumKeyConstraints.builder().build()) { it.toBuilder().build() }
    }
}
