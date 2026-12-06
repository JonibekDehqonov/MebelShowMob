package com.mebelshow.core.design.glass

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect
import android.graphics.RenderEffect as AndroidRenderEffect

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
internal actual fun createDropletLens(): DropletLens = AgslDropletLens()

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private class AgslDropletLens : DropletLens {
    private val shader = RuntimeShader(DROPLET_LENS_SHADER)

    override fun renderEffect(droplet: Droplet): RenderEffect {
        shader.setFloatUniform(LENS_ENDS, droplet.left, droplet.right)
        shader.setFloatUniform(LENS_SHAPE, droplet.centerY, droplet.radius, droplet.waist)
        shader.setFloatUniform(LENS_MOTION, droplet.motion)

        // Эффект запоминает значения при создании, поэтому на каждый кадр он новый.
        return AndroidRenderEffect.createRuntimeShaderEffect(shader, LENS_CONTENT).asComposeRenderEffect()
    }
}
