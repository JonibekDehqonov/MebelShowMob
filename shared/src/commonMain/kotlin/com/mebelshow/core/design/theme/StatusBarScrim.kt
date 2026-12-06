package com.mebelshow.core.design.theme

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp

/** Насколько плотно закрыто содержимое под часами: время читается даже над чёрным фото. */
internal const val STATUS_BAR_SCRIM_ALPHA = 0.85f

/** Ниже часов подложка плавно исчезает, чтобы не было видно её края. */
private val FadeHeight = 24.dp

/**
 * Мягкая подложка под часами и значками системы. Содержимое уходит под них
 * при прокрутке, и без подложки время сливается с карточками и чипами.
 */
@Composable
internal fun Modifier.statusBarScrim(insets: WindowInsets = WindowInsets.statusBars): Modifier {
    val color = AppTheme.colors.background

    return drawBehind {
        val statusBar = insets.getTop(this).toFloat()

        // На компьютере строки состояния нет — и закрывать нечего.
        if (statusBar > 0f) {
            val height = statusBar + FadeHeight.toPx()
            val solid = color.copy(alpha = STATUS_BAR_SCRIM_ALPHA)
            val gradient = Brush.verticalGradient(
                0f to solid,
                statusBar / height to solid,
                1f to color.copy(alpha = 0f),
                endY = height,
            )

            drawRect(gradient, size = Size(size.width, height))
        }
    }
}
