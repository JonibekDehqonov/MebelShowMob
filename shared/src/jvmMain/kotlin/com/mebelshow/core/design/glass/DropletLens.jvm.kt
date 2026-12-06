package com.mebelshow.core.design.glass

import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect
import org.jetbrains.skia.ImageFilter
import org.jetbrains.skia.RuntimeEffect
import org.jetbrains.skia.RuntimeShaderBuilder

internal actual fun createDropletLens(): DropletLens = SkslDropletLens()

private class SkslDropletLens : DropletLens {
    private val builder = RuntimeShaderBuilder(RuntimeEffect.makeForShader(DROPLET_LENS_SHADER))

    override fun renderEffect(droplet: Droplet): RenderEffect {
        builder.uniform(LENS_ENDS, droplet.left, droplet.right)
        builder.uniform(LENS_SHAPE, droplet.centerY, droplet.radius, droplet.waist)
        builder.uniform(LENS_MOTION, droplet.motion)

        return ImageFilter.makeRuntimeShader(builder, LENS_CONTENT, null).asComposeRenderEffect()
    }
}
