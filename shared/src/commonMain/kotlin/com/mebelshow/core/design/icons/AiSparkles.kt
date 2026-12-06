package com.mebelshow.core.design.icons

import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import com.mebelshow.core.design.theme.AiGradient

/** Искры в градиенте ИИ. Рядом всегда есть подпись, поэтому для озвучки иконка пустая. */
@Composable
internal fun AiSparkles(modifier: Modifier = Modifier) {
    Icon(
        imageVector = AppIcons.Sparkles,
        contentDescription = null,
        tint = Color.Black,
        modifier = modifier
            // Отдельный слой: иначе SrcIn закрасит и то, что нарисовано под иконкой.
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithCache {
                val gradient = Brush.linearGradient(AiGradient)

                onDrawWithContent {
                    drawContent()
                    drawRect(gradient, blendMode = BlendMode.SrcIn)
                }
            },
    )
}
