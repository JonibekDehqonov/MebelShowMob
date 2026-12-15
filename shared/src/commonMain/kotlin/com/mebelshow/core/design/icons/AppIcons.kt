package com.mebelshow.core.design.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

private const val VIEWPORT = 24f
private const val STROKE = 1.8f

/**
 * Иконки Lucide — те же контуры, что на сайте (components/lucide.blade.php).
 * Новую иконку берём оттуда же, чтобы приложение и сайт не разошлись.
 */
internal object AppIcons {
    val Home by icon("M3 10.5 12 3l9 7.5V20a1 1 0 0 1-1 1h-5v-6H9v6H4a1 1 0 0 1-1-1v-9.5Z")
    val Grid by icon("M3 3h7v7H3zM14 3h7v7h-7zM3 14h7v7H3zM14 14h7v7h-7z")
    val Store by icon(
        "M3 9l1.5-5h15L21 9",
        "M3 9h18v2a3 3 0 0 1-6 0 3 3 0 0 1-6 0 3 3 0 0 1-6 0Z",
        "M5 12v8h14v-8",
        "M10 20v-5h4v5",
    )
    val Pin by icon(
        "M20 10c0 6-8 12-8 12s-8-6-8-12a8 8 0 0 1 16 0Z",
        "M12 7a3 3 0 1 0 0 6 3 3 0 0 0 0-6Z",
    )
    val Search by icon("M18 11a7 7 0 1 1-14 0 7 7 0 0 1 14 0Z", "m20 20-4.3-4.3")
    val Filter by icon("M3 6h18M6 12h12M10 18h4")
    val Sort by icon("M3 7h13M3 12h9M3 17h5", "M18 8v12m0 0-3-3m3 3 3-3")
    val Check by icon("M20 6 9 17l-5-5")
    val Close by icon("M18 6 6 18M6 6l12 12")
    val Percent by icon(
        "M19 5 5 19",
        "M8 5a3 3 0 1 0 0 6 3 3 0 0 0 0-6Z",
        "M16 13a3 3 0 1 0 0 6 3 3 0 0 0 0-6Z",
    )
    val Phone by icon(
        "M22 16.9v3a2 2 0 0 1-2.2 2 19.8 19.8 0 0 1-8.6-3.1 19.5 19.5 0 0 1-6-6A19.8 19.8 0 0 1 2.1 4.2 " +
            "2 2 0 0 1 4.1 2h3a2 2 0 0 1 2 1.7c.1 1 .4 1.9.7 2.8a2 2 0 0 1-.5 2.1L8.1 9.9a16 16 0 0 0 6 6l1.3-1.2" +
            "a2 2 0 0 1 2.1-.5c.9.3 1.8.6 2.8.7a2 2 0 0 1 1.7 2Z",
    )
    val Sofa by icon(
        "M20 9V6a2 2 0 0 0-2-2H6a2 2 0 0 0-2 2v3",
        "M2 16a2 2 0 0 0 2 2h16a2 2 0 0 0 2-2v-5a2 2 0 0 0-4 0v2H6v-2a2 2 0 0 0-4 0Z",
        "M4 18v2M20 18v2M12 4v9",
    )
    val Sparkles by icon(
        "M9.94 15.5A2 2 0 0 0 8.5 14.06l-6.14-1.58a.5.5 0 0 1 0-.96L8.5 9.94A2 2 0 0 0 9.94 8.5l1.58-6.14" +
            "a.5.5 0 0 1 .96 0L14.06 8.5A2 2 0 0 0 15.5 9.94l6.14 1.58a.5.5 0 0 1 0 .96L15.5 14.06" +
            "a2 2 0 0 0-1.44 1.44l-1.58 6.14a.5.5 0 0 1-.96 0Z",
        "M20 3v4M22 5h-4M4 17v2M5 18H3",
    )

    val Heart by icon(HEART)

    /** Залитое сердечко — товар в избранном. */
    val HeartFilled by icon(HEART, filled = true)

    // Страница товара.
    val Back by icon("m15 18-6-6 6-6")
    val ChevronRight by icon("m9 18 6-6-6-6")
    val ChevronDown by icon("m6 9 6 6 6-6")

    /** Как в iOS: квадрат со стрелкой вверх. */
    val Share by icon("M12 2v13", "m8 6 4-4 4 4", "M8 10H6a2 2 0 0 0-2 2v8a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-8a2 2 0 0 0-2-2h-2")
    val Copy by icon(
        "M10 8h10a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2H10a2 2 0 0 1-2-2V10a2 2 0 0 1 2-2Z",
        "M4 16a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h10a2 2 0 0 1 2 2",
    )
    val Play by icon("M6 3l14 9-14 9V3Z", filled = true)

    /** «Маршрут» — как на сайте, бумажный самолётик. */
    val Route by icon("M3 11l19-9-9 19-2-8-8-2Z")
    val Message by icon("M21 12a8 8 0 0 1-11.6 7.1L3 21l1.9-6.4A8 8 0 1 1 21 12Z")
    val Clock by icon("M21 12a9 9 0 1 1-18 0 9 9 0 0 1 18 0Z", "M12 7v5l3 2")
    val ZoomIn by icon("M18 11a7 7 0 1 1-14 0 7 7 0 0 1 14 0Z", "m20 20-4.3-4.3", "M11 8v6M8 11h6")
    val ZoomOut by icon("M18 11a7 7 0 1 1-14 0 7 7 0 0 1 14 0Z", "m20 20-4.3-4.3", "M8 11h6")
    val Send by icon("M3 11l19-9-9 19-2-8-8-2Z")
    val ArrowUp by icon("M12 19V5", "m5 12 7-7 7 7")
    val Refresh by icon("M3 12a9 9 0 1 0 2.6-6.4L3 8", "M3 3v5h5")

    /** Lucide wifi-off: на сайте её нет, контуры из самой библиотеки. */
    val WifiOff by icon(
        "M12 20h.01",
        "M8.5 16.429a5 5 0 0 1 7 0",
        "M5 12.859a10 10 0 0 1 5.17-2.69",
        "M19 12.859a10 10 0 0 0-2.007-1.523",
        "M2 8.82a15 15 0 0 1 4.177-2.643",
        "M22 8.82a15 15 0 0 0-11.288-3.764",
        "m2 2 20 20",
    )
    val Camera by icon(
        "M14.5 4h-5L7 7H4a2 2 0 0 0-2 2v9a2 2 0 0 0 2 2h16a2 2 0 0 0 2-2V9a2 2 0 0 0-2-2h-3l-2.5-3Z",
        "M12 16a3 3 0 1 0 0-6 3 3 0 0 0 0 6Z",
    )
    val Image by icon(
        "M5 3h14a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2Z",
        "M9 7a2 2 0 1 0 0 4 2 2 0 0 0 0-4Z",
        "m21 15-3.1-3.1a2 2 0 0 0-2.8 0L6 21",
    )

    // Контакты — из components/contact-icon.blade.php.
    val Telegram by icon(
        "M21.5 4 2.8 11.2c-.8.3-.8 1.4 0 1.7l4.6 1.6 1.8 5.4c.2.7 1.1.9 1.6.3l2.5-2.7 4.7 3.5c.6.4 1.4.1 1.6-.6L22.9 5c.2-.8-.6-1.4-1.4-1Z",
        "m7.4 14.5 10.9-7.4-8.5 8.9",
    )
    val WhatsApp by icon(
        "M3 21l1.7-4.4A8.5 8.5 0 1 1 8 20.1L3 21Z",
        "M9.2 8.5c.2 1 .7 2 1.5 2.9.8.8 1.8 1.4 2.9 1.6l.9-1.1 2 .9-.3 1.4c-1.9.4-4-.5-5.6-2.1-1.6-1.6-2.4-3.7-2-5.6l1.4-.3.9 2-1.7.3Z",
    )
    val Instagram by icon(
        "M8 3h8a5 5 0 0 1 5 5v8a5 5 0 0 1-5 5H8a5 5 0 0 1-5-5V8a5 5 0 0 1 5-5Z",
        "M15.5 12a3.5 3.5 0 1 1-7 0 3.5 3.5 0 0 1 7 0Z",
        "M18.5 6.5a1 1 0 1 1-2 0 1 1 0 0 1 2 0Z",
    )
    val Email by icon("M5 5h14a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2Z", "m3 7 9 6 9-6")
    val Globe by icon("M21 12a9 9 0 1 1-18 0 9 9 0 0 1 18 0Z", "M3 12h18M12 3a15 15 0 0 1 0 18 15 15 0 0 1 0-18Z")
}

private const val HEART =
    "M19 14c1.5-1.5 2.5-3.2 2.5-5A4.5 4.5 0 0 0 12 6.5 4.5 4.5 0 0 0 2.5 9c0 1.8 1 3.5 2.5 5l7 7 7-7Z"

/** Контур разбирается при первом показе иконки, а не при запуске приложения. Цвет задаёт tint у Icon. */
private fun icon(vararg paths: String, filled: Boolean = false): Lazy<ImageVector> = lazy {
    ImageVector.Builder(
        defaultWidth = VIEWPORT.dp,
        defaultHeight = VIEWPORT.dp,
        viewportWidth = VIEWPORT,
        viewportHeight = VIEWPORT,
    ).apply {
        paths.forEach { path ->
            addPath(
                pathData = addPathNodes(path),
                fill = if (filled) SolidColor(Color.Black) else null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = STROKE,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
    }.build()
}
