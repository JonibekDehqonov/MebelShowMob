package com.mebelshow.core.design.components

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mebelshow.core.design.glass.glass
import com.mebelshow.core.design.glass.glassChip
import com.mebelshow.core.design.icons.AiSparkles
import com.mebelshow.core.design.icons.AppIcons
import com.mebelshow.core.design.theme.AiGradient
import com.mebelshow.core.design.theme.AppDimens
import com.mebelshow.core.design.theme.AppShapes
import com.mebelshow.core.design.theme.AppTheme
import com.mebelshow.resources.Res
import com.mebelshow.resources.ai_ask
import com.mebelshow.resources.favorite_add
import com.mebelshow.resources.favorite_remove
import org.jetbrains.compose.resources.stringResource

private const val DISABLED_ALPHA = 0.4f

/** Поля кнопки по бокам. Узкие — для панелей, где кнопок несколько. */
internal enum class ButtonPadding(val horizontal: Dp) {
    Regular(20.dp),
    Compact(12.dp),
}

private val ButtonIconSize = 20.dp
private val ButtonIconGap = 8.dp

/** Главное действие экрана. На одном экране такая кнопка одна. */
@Composable
internal fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    padding: ButtonPadding = ButtonPadding.Regular,
) {
    PillButton(
        text = text,
        onClick = onClick,
        contentColor = AppTheme.colors.onAccent,
        surface = Modifier.background(AppTheme.colors.accent, AppShapes.Pill),
        modifier = modifier,
        enabled = enabled,
        padding = padding,
        leading = icon?.let { { ButtonIcon(it, AppTheme.colors.onAccent) } },
    )
}

@Composable
internal fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    padding: ButtonPadding = ButtonPadding.Regular,
) {
    PillButton(
        text = text,
        onClick = onClick,
        contentColor = AppTheme.colors.text,
        surface = Modifier.glassChip(AppShapes.Pill),
        modifier = modifier,
        enabled = enabled,
        padding = padding,
        leading = icon?.let { { ButtonIcon(it, AppTheme.colors.text) } },
    )
}

/**
 * Сколько места нужно кнопке, чтобы надпись встала в одну строку — с учётом размера шрифта
 * в настройках телефона. По этому панель решает, что на ней поместится.
 */
@Composable
internal fun rememberButtonWidth(): (text: String, hasIcon: Boolean, padding: ButtonPadding) -> Dp {
    val measurer = rememberTextMeasurer()
    val style = AppTheme.typography.button
    val density = LocalDensity.current

    return remember(measurer, style, density) {
        { text, hasIcon, padding ->
            val textWidth = with(density) { measurer.measure(text, style, maxLines = 1).size.width.toDp() }
            val iconWidth = if (hasIcon) ButtonIconSize + ButtonIconGap else 0.dp

            textWidth + iconWidth + padding.horizontal * 2
        }
    }
}

/** Вход в ИИ. Градиентная рамка только у него, чтобы его сразу узнавали. */
@Composable
internal fun AiButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    PillButton(
        text = stringResource(Res.string.ai_ask),
        onClick = onClick,
        contentColor = AppTheme.colors.text,
        surface = Modifier
            .background(AppTheme.colors.surface, AppShapes.Pill)
            .border(1.5.dp, Brush.linearGradient(AiGradient), AppShapes.Pill),
        modifier = modifier,
        leading = { AiSparkles(Modifier.size(20.dp)) },
    )
}

/**
 * Круглая кнопка для стеклянных панелей (TopBar, BottomBar).
 * [contentDescription] обязателен: другой подписи у неё нет.
 *
 * @param marked точка в углу: здесь что-то выбрано. О выборе должен сказать и [contentDescription].
 */
@Composable
internal fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    marked: Boolean = false,
    tint: Color = AppTheme.colors.text,
) {
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(AppDimens.IconButtonSize)
            .glass(AppShapes.Pill, interactionSource)
            .clip(AppShapes.Pill)
            .clickable(interactionSource, LocalIndication.current, role = Role.Button, onClick = onClick),
    ) {
        Icon(icon, contentDescription, Modifier.size(18.dp), tint = tint)

        if (marked) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(8.dp)
                    .background(AppTheme.colors.accent, AppShapes.Pill),
            )
        }
    }
}

/** Сердечко на фото: видно 40 dp, нажимается 48. */
@Composable
internal fun FavoriteButton(
    isFavorite: Boolean,
    onFavoriteChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = stringResource(if (isFavorite) Res.string.favorite_remove else Res.string.favorite_add)
    // Красный на полупрозрачном теряется над тёмным фото, поэтому под ним сплошной круг.
    val surface = if (isFavorite) {
        Modifier.background(AppTheme.colors.surface, AppShapes.Pill)
    } else {
        Modifier.glassChip(AppShapes.Pill)
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(AppDimens.FavoriteButtonSize)
            .then(surface)
            .clip(AppShapes.Pill)
            .clickable(role = Role.Button) { onFavoriteChange(!isFavorite) }
            .semantics { contentDescription = label },
    ) {
        Icon(
            imageVector = if (isFavorite) AppIcons.HeartFilled else AppIcons.Heart,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = if (isFavorite) AppTheme.colors.like else AppTheme.colors.text,
        )
    }
}

@Composable
private fun PillButton(
    text: String,
    onClick: () -> Unit,
    contentColor: Color,
    surface: Modifier,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    padding: ButtonPadding = ButtonPadding.Regular,
    leading: (@Composable () -> Unit)? = null,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(ButtonIconGap, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .alpha(if (enabled) 1f else DISABLED_ALPHA)
            // Не height: с крупным шрифтом кнопка растёт, а не обрезает надпись.
            .heightIn(min = AppDimens.ButtonHeight)
            .then(surface)
            .clip(AppShapes.Pill)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = padding.horizontal, vertical = 8.dp),
    ) {
        leading?.invoke()
        Text(text, color = contentColor, style = AppTheme.typography.button, textAlign = TextAlign.Center)
    }
}

@Composable
private fun ButtonIcon(icon: ImageVector, tint: Color) {
    Icon(icon, contentDescription = null, modifier = Modifier.size(ButtonIconSize), tint = tint)
}
