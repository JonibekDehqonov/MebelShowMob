package com.mebelshow.core.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.unit.dp
import com.mebelshow.core.design.glass.GlassScaffold
import com.mebelshow.core.design.glass.glass
import com.mebelshow.core.design.theme.AppColors
import com.mebelshow.core.design.theme.AppDimens
import com.mebelshow.core.design.theme.AppShapes
import com.mebelshow.core.design.theme.AppTheme
import com.mebelshow.testing.ScreenshotConfig
import com.mebelshow.testing.renderScreenshot
import org.jetbrains.skia.Image
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertTrue

/** Пороги WCAG AA для обычного текста и для значков. */
private const val TEXT_CONTRAST = 4.5f
private const val ICON_CONTRAST = 3f

private const val WIDTH_DP = 390
private const val SLOT_HEIGHT_DP = 200

/**
 * Стекло с преломлением неоднородно: у края оно прозрачное, под надписями
 * плотнее. Формулой это не посчитать, поэтому рисуем его над худшими фото
 * и проверяем каждую точку там, где стоят надписи.
 */
class GlassReadabilityTest {
    @Test
    fun bottomBarLabelsAreReadable() = forEachCase { photo, dark ->
        // Длинные «Bosh sahifa» и «Saralangan» в углах подходят к краю на 6,3 dp.
        val area = renderGlass("bar", AppDimens.BottomBarHeight.value, labelHeight = 38f, inset = 6f, photo, dark)

        area.check(TEXT_CONTRAST) { listOf(it.onGlassMuted to Color.Transparent, it.text to it.accentTint) }
    }

    @Test
    fun searchHintIsReadable() = forEachCase { photo, dark ->
        val area = renderGlass("search", AppDimens.SearchBarHeight.value, labelHeight = 20f, inset = 10f, photo, dark)

        area.check(TEXT_CONTRAST) { listOf(it.onGlassMuted to Color.Transparent) }
    }

    @Test
    fun roundButtonIconIsVisible() = forEachCase { photo, dark ->
        val size = AppDimens.IconButtonSize.value
        val area = renderGlass("button", size, labelHeight = 18f, inset = 9f, photo, dark, width = size)

        area.check(ICON_CONTRAST) { listOf(it.text to Color.Transparent) }
    }

    private class Area(val name: String, val colors: AppColors, val pixels: List<Color>) {
        /** [pairs]: надпись и то, что лежит между ней и стеклом. */
        fun check(required: Float, pairs: (AppColors) -> List<Pair<Color, Color>>) {
            pairs(colors).forEach { (content, layer) ->
                val worst = pixels.minOf { contrast(content, layer.compositeOver(it)) }

                assertTrue(worst >= required, "$name: контраст $worst, нужно не меньше $required")
            }
        }
    }

    private fun forEachCase(check: (photo: Color, dark: Boolean) -> Unit) {
        listOf(Color.Black, Color.White).forEach { photo ->
            listOf(false, true).forEach { dark -> check(photo, dark) }
        }
    }

    /**
     * Возвращает точки, где могут стоять надписи: полосу высотой [labelHeight]
     * посередине, но не ближе [inset] к скруглённому краю. Все размеры в dp.
     */
    private fun renderGlass(
        element: String,
        height: Float,
        labelHeight: Float,
        inset: Float,
        photo: Color,
        dark: Boolean,
        width: Float = WIDTH_DP.toFloat(),
    ): Area {
        val name = "readability-$element-${if (photo == Color.Black) "black" else "white"}-${if (dark) "dark" else "light"}"
        var colors: AppColors? = null

        val file = renderScreenshot(name, ScreenshotConfig(darkTheme = dark, widthDp = WIDTH_DP)) {
            colors = AppTheme.colors

            GlassScaffold(
                bottomBar = {
                    Box(Modifier.fillMaxWidth().height(SLOT_HEIGHT_DP.dp), Alignment.TopStart) {
                        Box(Modifier.size(width.dp, height.dp).glass(AppShapes.Pill))
                    }
                },
            ) { Box(Modifier.fillMaxSize().background(photo)) }
        }

        val map = Image.makeFromEncoded(file.readBytes()).toComposeImageBitmap().toPixelMap()
        val scale = map.width / WIDTH_DP.toFloat()
        val top = map.height - (SLOT_HEIGHT_DP * scale).roundToInt()
        val radius = height / 2
        val pixels = buildList {
            for (y in 0 until (height * scale).roundToInt()) {
                for (x in 0 until (width * scale).roundToInt()) {
                    val fromMiddle = (y + 0.5f) / scale - radius
                    val xDp = (x + 0.5f) / scale
                    // Расстояние до края считаем от оси между центрами скруглений.
                    val toEdge = radius - hypot(xDp - xDp.coerceIn(radius, width - radius), fromMiddle)

                    if (abs(fromMiddle) <= labelHeight / 2 && toEdge >= inset) add(map[x, top + y])
                }
            }
        }

        return Area(name, checkNotNull(colors), pixels)
    }
}

private fun contrast(first: Color, second: Color): Float {
    val a = first.luminance() + 0.05f
    val b = second.luminance() + 0.05f

    return max(a, b) / min(a, b)
}
