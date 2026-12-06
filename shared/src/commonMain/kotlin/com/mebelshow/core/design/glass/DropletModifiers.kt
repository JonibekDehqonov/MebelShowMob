package com.mebelshow.core.design.glass

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import com.mebelshow.core.design.theme.AppTheme

/** Меньшее искажение уже не разглядеть. */
private const val MIN_LENS_MOTION = 0.01f

/** Рисует каплю под содержимым. [droplet] вызывается на каждом кадре анимации. */
@Composable
internal fun Modifier.droplet(droplet: (Size) -> Droplet): Modifier {
    val colors = AppTheme.colors

    return drawWithCache {
        val path = Path()
        val rim = Stroke(RimWidth.toPx())
        // Капля светлее сверху и плотнее снизу: свет проходит её насквозь.
        val fill = Brush.verticalGradient(listOf(colors.accentTint.copy(alpha = colors.accentTint.alpha / 2), colors.accentTint))

        onDrawBehind {
            val shape = droplet(size)
            shape.outlineTo(path)

            drawPath(path, fill)
            drawPath(
                path = path,
                brush = Brush.linearGradient(
                    colors = colors.glassRim,
                    start = Offset(shape.left, 0f),
                    end = Offset(shape.right, size.height),
                ),
                style = rim,
            )
        }
    }
}

/** Пока капля плывёт, содержимое под ней видно как сквозь воду. В покое эффекта нет. */
@Composable
internal fun Modifier.dropletLens(droplet: (Size) -> Droplet): Modifier {
    if (LocalGlassSupport.current != GlassSupport.Refraction) return this

    val lens = remember { createDropletLens() }

    return graphicsLayer {
        val shape = droplet(size)
        renderEffect = if (shape.motion > MIN_LENS_MOTION) lens.renderEffect(shape) else null
    }
}
