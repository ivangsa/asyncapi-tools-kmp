@file:JvmName("BloodBlocking")

package com.asyncapi.kmp.modelina.generators

import com.asyncapi.kmp.modelina.generators.blood.BloodCompleteModelOptions
import com.asyncapi.kmp.modelina.generators.blood.BloodGenerator
import com.asyncapi.kmp.modelina.input.AbstractInputProcessor
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import com.asyncapi.kmp.modelina.metamodel.OutputModel

/** [BloodGenerator.generateToPackageResolvingRefs], blocking the calling thread. */
@JvmOverloads
public fun BloodGenerator.generateToPackageResolvingRefsBlocking(
    input: Any?,
    outputDirectory: String,
    completeOptions: BloodCompleteModelOptions = BloodCompleteModelOptions(),
    baseUri: String = AbstractInputProcessor.DEFAULT_BASE_URI,
): List<OutputModel> =
    generateToPackage(if (input is InputMetaModel) input else processResolvingRefsBlocking(input, baseUri), outputDirectory, completeOptions)
