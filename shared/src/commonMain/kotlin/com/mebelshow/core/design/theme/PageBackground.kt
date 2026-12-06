package com.mebelshow.core.design.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

internal const val TINT_ALPHA = 0.55f

/** Центры пятен в долях экрана, в том же порядке, что [AppColors.backgroundTints]. */
private val TintCenters = listOf(Offset(0.06f, 0.04f), Offset(0.96f, 0.16f), Offset(0.84f, 0.68f))

/** Радиус пятна в долях ширины: узкие пятна выглядят как грязь, широкие сливаются. */
private const val TINT_RADIUS = 0.95f

/** Тёплый фон с мягкими пятнами света. Без пятен стеклу нечего преломлять. */
@Composable
internal fun Modifier.pageBackground(): Modifier {
    val colors = AppTheme.colors

    return drawWithCache {
        val tints = colors.backgroundTints.zip(TintCenters).map { (color, center) -> tint(color, center, size) }

        onDrawBehind {
            drawRect(colors.background)
            tints.forEach { drawRect(it) }
        }
    }
}

private fun tint(color: Color, center: Offset, size: Size) = Brush.radialGradient(
    colors = listOf(color.copy(alpha = TINT_ALPHA), color.copy(alpha = 0f)),
    center = Offset(center.x * size.width, center.y * size.height),
    radius = (size.width * TINT_RADIUS).coerceAtLeast(1f),
)
