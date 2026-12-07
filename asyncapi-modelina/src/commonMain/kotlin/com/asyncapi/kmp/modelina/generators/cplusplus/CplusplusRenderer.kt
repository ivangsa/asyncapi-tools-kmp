package com.asyncapi.kmp.modelina.generators.cplusplus

import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import com.asyncapi.kmp.modelina.render.AbstractRenderer
import com.asyncapi.kmp.modelina.render.CommonPreset

/**
 * Common renderer for C++.
 *
 * Upstream: src/generators/cplusplus/CplusplusRenderer.ts
 */
public abstract class CplusplusRenderer<R : CplusplusRenderer<R, P, M>, P : CommonPreset<R, M>, M : ConstrainedMetaModel> internal constructor(
    options: CplusplusOptions,
    presets: List<P>,
    model: M,
    inputModel: InputMetaModel,
    public val dependencyManager: CplusplusDependencyManager,
) : AbstractRenderer<CplusplusOptions, R, P, M>(options, presets, model, inputModel)
