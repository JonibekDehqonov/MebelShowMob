package com.mebelshow.core.design.glass

import androidx.compose.runtime.staticCompositionLocalOf

/** Что телефон умеет рисовать под стеклом — от лучшего к простому. */
enum class GlassSupport {
    /** Размытие и преломление по краю: Android 13+, iOS. */
    Refraction,

    /** Только размытие: Android 12. */
    Blur,

    /** Плотная полупрозрачная заливка: Android 8–11 и режим «Уменьшение прозрачности». */
    None,
}

internal expect fun platformGlassSupport(): GlassSupport

/** Читается один раз при запуске. Подменяется в тестах и на экране образцов. */
val LocalGlassSupport = staticCompositionLocalOf { platformGlassSupport() }
