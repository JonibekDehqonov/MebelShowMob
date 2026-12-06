package com.mebelshow.core.design.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Цвета дизайн-системы «Liquid Glass + Графит». Акцент один — графит.
 * Красный — только сердечко, зелёный — только «открыто»; золото ([BrandGold])
 * и градиент ИИ ([AiGradient]) живут отдельно, чтобы не попасть в обычные элементы.
 *
 * Прозрачность стекла подобрана по контрасту: текст на нём читается (4.5:1)
 * даже над чёрной или белой фотографией. Это проверяют AppColorsTest
 * и GlassReadabilityTest.
 */
@Immutable
data class AppColors(
    val isDark: Boolean,
    val accent: Color,
    val onAccent: Color,
    /** Подложка активного пункта нижней панели. */
    val accentTint: Color,
    val background: Color,
    /** Мягкие пятна света на фоне: слева сверху, справа сверху, внизу. */
    val backgroundTints: List<Color>,
    val surface: Color,
    val text: Color,
    /** Второстепенный текст на фоне и карточках. На стекле — [onGlassMuted]. */
    val textMuted: Color,
    val line: Color,
    /** Подложка фото, пока оно грузится. */
    val photo: Color,
    val like: Color,
    val open: Color,
    /** Панель с преломлением: лёгкий оттенок всего стекла, у края остаётся только он. */
    val glassTint: Color,
    /** Там же: мягкое пятно под надписями, без него их не прочесть над фото. */
    val glassScrim: Color,
    /** Панель с обычным размытием: оттенок ровный по всей площади. */
    val glassPanel: Color,
    /** Та же панель там, где размытия нет: плотнее, иначе чужой текст виден сквозь подписи. */
    val glassPanelFallback: Color,
    /** Плашки на фото и чипы: без размытия, сверху вниз. */
    val glassChip: List<Color>,
    /** Выбранный чип: стекло с оттенком графита, как капля в нижней панели. Лежит на фоне страницы. */
    val glassChipSelected: List<Color>,
    /** Блик в верхней половине выбранного чипа: свет на выпуклом стекле. */
    val glassGloss: List<Color>,
    /** Блик по краю стекла, от левого верхнего угла к правому нижнему. */
    val glassRim: List<Color>,
    val onGlassMuted: Color,
    val shadow: Color,
)

internal val LightAppColors = AppColors(
    isDark = false,
    accent = Color(0xFF1C1C1E),
    onAccent = Color.White,
    accentTint = Color(0xFF1C1C1E).copy(alpha = 0.10f),
    background = Color(0xFFF4F1EC),
    backgroundTints = listOf(Color(0xFFEADBC8), Color(0xFFC9D6DF), Color(0xFFE8C9B5)),
    surface = Color.White,
    text = Color(0xFF111111),
    textMuted = Color(0xFF5F5C57),
    line = Color(0xFF101010).copy(alpha = 0.08f),
    photo = Color(0xFFEFEAE3),
    like = Color(0xFFE5484D),
    open = Color(0xFF2E6B3E),
    glassTint = Color.White.copy(alpha = 0.10f),
    glassScrim = Color.White.copy(alpha = 0.62f),
    glassPanel = Color.White.copy(alpha = 0.58f),
    glassPanelFallback = Color.White.copy(alpha = 0.95f),
    glassChip = listOf(Color.White.copy(alpha = 0.80f), Color.White.copy(alpha = 0.62f)),
    glassChipSelected = listOf(Color(0xFF1C1C1E).copy(alpha = 0.08f), Color(0xFF1C1C1E).copy(alpha = 0.18f)),
    glassGloss = listOf(Color.White.copy(alpha = 0.75f), Color.White.copy(alpha = 0f)),
    glassRim = listOf(Color.White, Color.White.copy(alpha = 0.30f), Color.White.copy(alpha = 0.80f)),
    onGlassMuted = Color(0xFF2B2926),
    shadow = Color.Black.copy(alpha = 0.08f),
)

internal val DarkAppColors = AppColors(
    isDark = true,
    accent = Color(0xFFF5F3EF),
    onAccent = Color(0xFF111111),
    accentTint = Color.White.copy(alpha = 0.07f),
    background = Color(0xFF141312),
    backgroundTints = listOf(Color(0xFF4A3A2C), Color(0xFF2C3A44), Color(0xFF553826)),
    surface = Color(0xFF1E1D1B),
    text = Color(0xFFF5F3EF),
    textMuted = Color(0xFFA8A39B),
    line = Color.White.copy(alpha = 0.10f),
    photo = Color(0xFF2A2825),
    // Светлее, чем днём: на тёмном стекле обычный красный теряется.
    like = Color(0xFFFF6B70),
    open = Color(0xFF6FBF83),
    glassTint = Color(0xFF1E1E20).copy(alpha = 0.40f),
    glassScrim = Color(0xFF1E1E20).copy(alpha = 0.60f),
    glassPanel = Color(0xFF1E1E20).copy(alpha = 0.74f),
    glassPanelFallback = Color(0xFF1E1E20).copy(alpha = 0.95f),
    glassChip = listOf(Color(0xFF1E1E20).copy(alpha = 0.78f), Color(0xFF1E1E20).copy(alpha = 0.70f)),
    glassChipSelected = listOf(Color.White.copy(alpha = 0.20f), Color.White.copy(alpha = 0.12f)),
    glassGloss = listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0f)),
    glassRim = listOf(
        Color.White.copy(alpha = 0.50f),
        Color.White.copy(alpha = 0.10f),
        Color.White.copy(alpha = 0.30f),
    ),
    onGlassMuted = Color(0xFFEDEAE4),
    shadow = Color.Black.copy(alpha = 0.35f),
)

/** Золото из знака MS: только «Show» в логотипе. */
internal val BrandGold = listOf(Color(0xFFE3C27A), Color(0xFFB88A45), Color(0xFF8F6A33))

/** Им помечено всё, что делает ИИ, — и больше ничего. */
internal val AiGradient = listOf(Color(0xFFF0A35E), Color(0xFFB07CF0), Color(0xFF6D8CF5))
