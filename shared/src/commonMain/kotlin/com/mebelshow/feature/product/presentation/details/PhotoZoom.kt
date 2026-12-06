package com.mebelshow.feature.product.presentation.details

import androidx.compose.animation.core.animate
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isFinite
import androidx.compose.ui.util.lerp

internal const val MAX_ZOOM = 4f
internal const val DOUBLE_TAP_ZOOM = 2.5f

/**
 * Увеличение одного фото. Сдвиг считается от центра: фото рисуется увеличенным
 * вокруг середины экрана и сдвинутым на [offset].
 */
@Stable
internal class PhotoZoom {
    var scale by mutableFloatStateOf(1f)
        private set
    var offset by mutableStateOf(Offset.Zero)
        private set

    /** Размер области, где лежит фото: за её края увеличенное фото уводить нельзя. */
    var bounds = Size.Zero

    val isZoomed: Boolean
        get() = scale > 1.01f

    /**
     * Щипок и сдвиг двумя пальцами (или одним, когда фото уже увеличено).
     * Точка под пальцами остаётся под пальцами.
     *
     * @param centroid середина между пальцами относительно центра фото.
     */
    fun transform(zoomChange: Float, pan: Offset, centroid: Offset) {
        // Когда поднят последний палец, середины между пальцами уже нет (Offset.Unspecified — это NaN).
        // NaN в сдвиге уносит фото за пределы рисования, и на экране остаётся чёрный фон.
        if (!centroid.isFinite || !zoomChange.isFinite() || !pan.isFinite) {
            return
        }
        val newScale = (scale * zoomChange).coerceIn(1f, MAX_ZOOM)

        offset = clamp(centroid - (centroid - offset) * (newScale / scale) + pan, newScale)
        scale = newScale
    }

    /** Двойное нажатие: увеличить в точке нажатия или вернуть как было. */
    suspend fun toggle(at: Offset) {
        val targetScale = if (isZoomed) 1f else DOUBLE_TAP_ZOOM
        val targetOffset = if (isZoomed) Offset.Zero else clamp(at * (1 - targetScale), targetScale)

        animateTo(targetScale, targetOffset)
    }

    fun reset() {
        scale = 1f
        offset = Offset.Zero
    }

    private suspend fun animateTo(targetScale: Float, targetOffset: Offset) {
        val startScale = scale
        val startOffset = offset

        animate(0f, 1f) { progress, _ ->
            scale = lerp(startScale, targetScale, progress)
            offset = lerp(startOffset, targetOffset, progress)
        }
    }

    private fun clamp(value: Offset, scale: Float): Offset {
        val maxX = bounds.width * (scale - 1) / 2
        val maxY = bounds.height * (scale - 1) / 2

        return Offset(value.x.coerceIn(-maxX, maxX), value.y.coerceIn(-maxY, maxY))
    }
}

private fun lerp(start: Offset, stop: Offset, fraction: Float) =
    Offset(lerp(start.x, stop.x, fraction), lerp(start.y, stop.y, fraction))
