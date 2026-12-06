package com.mebelshow.core.design.glass

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.mebelshow.core.design.theme.AppColors
import com.mebelshow.core.design.theme.AppTheme
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.glass.GlassOptics
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.GlassTransformPivot
import dev.chrisbanes.haze.glass.GlassTransformTarget
import dev.chrisbanes.haze.glass.OpticalSizeValue
import dev.chrisbanes.haze.glass.RefractionProfile
import dev.chrisbanes.haze.glass.hazeGlass

/** Без преломления панель отделяет от содержимого только размытие, поэтому оно сильное. */
private val BlurRadius = 22.dp

/** А с преломлением фото должно угадываться: сильное размытие делает из стекла матовый пластик. */
private val RefractionBlurRadius = 6.dp

/** Край, на котором стекло гнёт изображение, как линза. */
private val RefractionEdge = 18.dp

internal val RimWidth = 1.dp

/** То, что просвечивает сквозь стекло. Задаёт [GlassScaffold]; без него стекло — просто заливка. */
internal val LocalGlassBackdrop = staticCompositionLocalOf<HazeState?> { null }

/**
 * Настоящее стекло: поиск и нижняя панель. Оно дорогое, поэтому на экране
 * 2–3 таких элемента, и никогда — в списках. Для чипов и плашек есть [glassChip].
 *
 * [interactionSource] — нажатия на сам элемент: от них стекло вспыхивает и чуть сжимается.
 */
@Composable
internal fun Modifier.glass(shape: RoundedCornerShape, interactionSource: InteractionSource? = null): Modifier {
    val colors = AppTheme.colors
    val backdrop = LocalGlassBackdrop.current
    val support = LocalGlassSupport.current
    val shadowed = dropShadow(shape, remember(colors) { glassShadow(colors) })

    if (backdrop == null || support == GlassSupport.None) {
        return shadowed.background(colors.glassPanelFallback, shape).glassRim(shape)
    }

    val input = remember(backdrop) { HazeInput.Backdrop(backdrop) }

    // Haze сравнивает стили по ссылке: без remember он пересчитывал бы эффект на каждом кадре.
    return if (support == GlassSupport.Refraction) {
        shadowed
            .hazeGlass(
                input = input,
                style = remember(colors, shape) { refractionStyle(colors, shape) },
                interactionSource = interactionSource,
                // Сжимаем вместе с надписью: иначе блик и пятно под ней отстают от стекла.
                interactionTransformTarget = GlassTransformTarget.MaterialAndContent,
                interactionTransformPivot = GlassTransformPivot.Center,
            )
            .dropShadow(shape, remember(colors) { labelScrim(colors) })
            .glassRim(shape)
    } else {
        shadowed
            .clip(shape)
            .hazeBlur(input, remember(colors) { blurStyle(colors) })
            .glassRim(shape)
    }
}

/** Лёгкое стекло без размытия: чипы, цена и сердечко на фото, вторичная кнопка. */
@Composable
internal fun Modifier.glassChip(shape: RoundedCornerShape): Modifier {
    val colors = AppTheme.colors

    return background(Brush.verticalGradient(colors.glassChip), shape).glassRim(shape)
}

/**
 * Выбранный чип — тоже стекло, а не сплошная заливка: оттенок графита, блик сверху
 * и светлый край, как у капли в нижней панели. Размытия нет — чипы стоят в списках.
 */
@Composable
internal fun Modifier.glassChipSelected(shape: RoundedCornerShape): Modifier {
    val colors = AppTheme.colors
    val fill = remember(colors) { Brush.verticalGradient(colors.glassChipSelected) }

    return background(fill, shape)
        .drawWithCache {
            // Блик занимает верхнюю половину и сходит на нет к середине.
            val gloss = Brush.verticalGradient(colors.glassGloss, startY = 0f, endY = size.height / 2)
            val outline = shape.createOutline(size, layoutDirection, this)

            onDrawBehind { drawOutline(outline, gloss) }
        }
        .glassRim(shape)
}

/** Блик по краю: свет падает слева сверху и выходит справа снизу. */
@Composable
private fun Modifier.glassRim(shape: RoundedCornerShape): Modifier {
    val rim = AppTheme.colors.glassRim

    return border(RimWidth, remember(rim) { Brush.linearGradient(rim) }, shape)
}

private fun glassShadow(colors: AppColors) = Shadow(
    radius = 24.dp,
    color = colors.shadow,
    offset = DpOffset(x = 0.dp, y = 8.dp),
)

/**
 * Пятно под надписями. Это тень меньше самого элемента: к краю она плавно
 * сходит на нет, и там стекло остаётся прозрачным.
 */
private fun labelScrim(colors: AppColors) = Shadow(
    radius = 6.dp,
    color = colors.glassScrim,
    spread = (-2).dp,
)

// Готовые стили Haze берут тему у системы, а у нас её может сменить пользователь, —
// поэтому цвета задаём сами.
private fun refractionStyle(colors: AppColors, shape: RoundedCornerShape) = GlassStyle {
    shape(shape)
    optics(
        GlassOptics.regular.copy(
            refractionStrength = 1f,
            refractionDisplacement = 56.dp,
            refractionProfile = RefractionProfile.Edge(RefractionEdge),
            refractionDetailIntensity = 1f,
            refractionFoldStrength = 0.5f,
            blurRadius = OpticalSizeValue.Fixed(RefractionBlurRadius),
            // Меньше 1 — и сквозь низкую панель проступает неразмытый текст.
            depth = OpticalSizeValue.Fixed(1f),
        ),
    )
    specularIntensity(1f)
    specularExponent(14f)
    ambientResponse(0.35f)
    chromaticAberrationStrength(0.2f)
    chromaMultiplier(1.4f)
    // Общую яркость Haze не меняет: оттенок и пятно под надписями подобраны по контрасту.
    contrast(0f)
    whitePoint(0f)
    backgroundColor(colors.background)
    tint(colors.glassTint)
    pressed {
        animate(
            toSpec = spring(stiffness = Spring.StiffnessMedium),
            fromSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        ) {
            lightingIntensity(1f)
            refractionMultiplier(1.4f)
            scale(0.97f)
        }
    }
}

private fun blurStyle(colors: AppColors) = HazeBlurStyle {
    blurRadius(BlurRadius)
    noiseFactor(0f)
    backgroundColor(colors.background)
    colorEffects(listOf(HazeColorEffect.tint(colors.glassPanel)))
    fallbackColorEffect(HazeColorEffect.tint(colors.glassPanelFallback))
}
