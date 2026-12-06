package com.mebelshow.testing

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import com.mebelshow.core.design.glass.GlassSupport
import com.mebelshow.core.design.glass.LocalGlassSupport
import com.mebelshow.core.design.theme.AppTheme
import java.io.File
import java.util.Locale

private const val HEIGHT_DP = 844
private const val SCALE = 2
private const val FRAME_NANOS = 16_000_000L

/** Стеклу нужен записанный фон, а прокрутке — первая раскладка: одного кадра мало. */
private const val FRAMES = 6

internal data class ScreenshotConfig(
    val darkTheme: Boolean = false,
    val glass: GlassSupport = GlassSupport.Refraction,
    val language: String = "ru",
    val widthDp: Int = 390,
    val fontScale: Float = 1f,
    /** Пауза между кадрами: нужна, только когда картинки грузятся из сети. */
    val frameDelayMillis: Long = 0,
)

/**
 * Рисует экран размером с телефон без окна и эмулятора и кладёт PNG
 * в shared/build/screenshots. Заодно проверяет, что экран не падает.
 */
internal fun renderScreenshot(
    name: String,
    config: ScreenshotConfig = ScreenshotConfig(),
    content: @Composable () -> Unit,
): File = withLanguage(config.language) {
    val scene = ImageComposeScene(
        width = config.widthDp * SCALE,
        height = HEIGHT_DP * SCALE,
        density = Density(SCALE.toFloat(), config.fontScale),
    ) {
        CompositionLocalProvider(LocalGlassSupport provides config.glass) {
            AppTheme(darkTheme = config.darkTheme, content = content)
        }
    }

    try {
        repeat(FRAMES - 1) { frame ->
            scene.render(frame * FRAME_NANOS).close()
            Thread.sleep(config.frameDelayMillis)
        }

        val image = scene.render(FRAMES * FRAME_NANOS)
        val png = checkNotNull(image.encodeToData()) { "Не удалось сохранить $name" }

        File("build/screenshots/$name.png").apply {
            parentFile.mkdirs()
            writeBytes(png.bytes)
        }
    } finally {
        scene.close()
    }
}

/** Переводы выбираются по языку Java — как в обычном запуске на компьютере. */
private fun <T> withLanguage(language: String, block: () -> T): T {
    val previous = Locale.getDefault()
    Locale.setDefault(Locale.forLanguageTag(language))

    return try {
        block()
    } finally {
        Locale.setDefault(previous)
    }
}
