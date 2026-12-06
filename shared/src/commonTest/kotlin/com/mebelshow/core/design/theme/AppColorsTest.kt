package com.mebelshow.core.design.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import kotlin.math.max
import kotlin.math.min
import kotlin.test.Test
import kotlin.test.assertTrue

/** Порог WCAG AA для обычного текста и для значков. */
private const val TEXT_CONTRAST = 4.5f
private const val ICON_CONTRAST = 3f

/** Под стеклом может оказаться любое фото; эти два — худшие. */
private val WorstPhotos = listOf(Color.Black, Color.White)

class AppColorsTest {
    private val themes = listOf("светлая" to LightAppColors, "тёмная" to DarkAppColors)

    @Test
    fun textIsReadableOnPageBackground() = forEachTheme { theme, colors ->
        val tints = colors.backgroundTints.map { it.copy(alpha = TINT_ALPHA) }
        // Пятна накладываются друг на друга: берём и каждое отдельно, и все сразу.
        val backgrounds = tints.map { it.compositeOver(colors.background) } +
            tints.fold(colors.background) { background, tint -> tint.compositeOver(background) } +
            colors.background +
            colors.surface

        backgrounds.forEach { background ->
            assertContrast("$theme, текст на фоне", colors.text, background)
            assertContrast("$theme, второстепенный текст на фоне", colors.textMuted, background)
        }
    }

    @Test
    fun textIsReadableOnGlassOverAnyPhoto() = forEachTheme { theme, colors ->
        val glasses = listOf(colors.glassPanel, colors.glassPanelFallback) + colors.glassChip

        WorstPhotos.forEach { photo ->
            glasses.forEach { glass ->
                val surface = glass.compositeOver(photo)

                assertContrast("$theme, текст на стекле", colors.text, surface)
                assertContrast("$theme, второстепенный текст на стекле", colors.onGlassMuted, surface)
            }
        }
    }

    @Test
    fun selectedChipIsReadableOnPageAndSheet() = forEachTheme { theme, colors ->
        // Чипы стоят на фоне страницы и окна фильтра; тёмный конец градиента — худший.
        listOf(colors.background, colors.surface).forEach { page ->
            val chip = colors.glassChipSelected.last().compositeOver(page)

            assertContrast("$theme, выбранный чип", colors.text, chip)
        }
    }

    @Test
    fun activeTabIsReadableOverAnyPhoto()= forEachTheme { theme, colors ->
        WorstPhotos.forEach { photo ->
            listOf(colors.glassPanel, colors.glassPanelFallback).forEach { glass ->
                val capsule = colors.accentTint.compositeOver(glass.compositeOver(photo))

                assertContrast("$theme, активный раздел", colors.text, capsule)
            }
        }
    }

    @Test
    fun clockIsReadableOverAnyPhoto() = forEachTheme { theme, colors ->
        // Значки системы чёрные на светлой теме и белые на тёмной.
        val clock = if (colors.isDark) Color.White else Color.Black

        WorstPhotos.forEach { photo ->
            val scrim = colors.background.copy(alpha = STATUS_BAR_SCRIM_ALPHA).compositeOver(photo)

            assertContrast("$theme, часы", clock, scrim)
        }
    }

    @Test
    fun accentAndSignalColorsAreVisible() = forEachTheme { theme, colors ->
        assertContrast("$theme, надпись на кнопке", colors.onAccent, colors.accent)
        assertContrast("$theme, «открыто»", colors.open, colors.surface)
        assertContrast("$theme, сердечко", colors.like, colors.surface, ICON_CONTRAST)
    }

    private fun forEachTheme(check: (String, AppColors) -> Unit) {
        themes.forEach { (name, colors) -> check(name, colors) }
    }

    private fun assertContrast(what: String, text: Color, background: Color, required: Float = TEXT_CONTRAST) {
        val actual = contrast(text, background)

        assertTrue(actual >= required, "$what: контраст $actual, нужно не меньше $required")
    }

    private fun contrast(first: Color, second: Color): Float {
        val a = first.luminance() + 0.05f
        val b = second.luminance() + 0.05f

        return max(a, b) / min(a, b)
    }
}
