package com.mebelshow.core.design.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MonotonicFrameClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mebelshow.core.design.glass.SteadyFrameClock
import com.mebelshow.core.design.glass.droplet
import com.mebelshow.core.design.glass.dropletBetween
import com.mebelshow.core.design.glass.dropletLens
import com.mebelshow.core.design.glass.glass
import com.mebelshow.core.design.icons.AiSparkles
import com.mebelshow.core.design.theme.AppDimens
import com.mebelshow.core.design.theme.AppShapes
import com.mebelshow.core.design.theme.AppTheme
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Пять подписей в одну строку при более крупном шрифте уже не помещаются. */
private const val MAX_FONT_SCALE = 1.15f
private val MinLabelSize = 8.dp

private const val PRESSED_SCALE = 0.90f
private val HeadSpring = spring<Float>(dampingRatio = 0.75f, stiffness = 220f)
private val TailSpring = spring<Float>(dampingRatio = 0.55f, stiffness = 80f)

/** [icon] = null — пункт помощника: вместо обычной иконки у него искры ИИ. */
@Immutable
data class BottomBarItem(val label: String, val icon: ImageVector?)

/** Плавающая стеклянная панель с разделами приложения. */
@Composable
internal fun AppBottomBar(
    items: List<BottomBarItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val limitedDensity = Density(density.density, density.fontScale.coerceAtMost(MAX_FONT_SCALE))

    CompositionLocalProvider(LocalDensity provides limitedDensity) {
        // Голова капли прыгает к новому разделу, хвост тяжелее и догоняет её, покачиваясь.
        val head = remember { Animatable(selectedIndex.toFloat()) }
        val tail = remember { Animatable(selectedIndex.toFloat()) }

        LaunchedEffect(selectedIndex) {
            val frames = checkNotNull(coroutineContext[MonotonicFrameClock])

            withContext(SteadyFrameClock(frames)) {
                launch { head.animateTo(selectedIndex.toFloat(), HeadSpring) }
                launch { tail.animateTo(selectedIndex.toFloat(), TailSpring) }
            }
        }

        Box(
            modifier = modifier
                .fillMaxWidth()
                // Без клавиатуры: она закрывает панель, а не поднимает её. Поле ввода над
                // клавиатурой каждый экран ставит сам (как в помощнике).
                .windowInsetsPadding(
                    WindowInsets.systemBars.union(WindowInsets.displayCutout)
                        .only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal),
                )
                .padding(AppDimens.BottomBarMargin)
                .height(AppDimens.BottomBarHeight)
                .glass(AppShapes.Pill)
                .padding(6.dp)
                // Положение читается при отрисовке: на каждом кадре панель не пересобирается.
                .droplet { size -> dropletBetween(head.value, tail.value, items.size, size.width, size.height) },
        ) {
            Row(
                Modifier
                    .selectableGroup()
                    .dropletLens { size -> dropletBetween(head.value, tail.value, items.size, size.width, size.height) },
            ) {
                items.forEachIndexed { index, item ->
                    BottomBarTab(
                        item = item,
                        selected = index == selectedIndex,
                        onClick = { onSelect(index) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun BottomBarTab(item: BottomBarItem, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val contentColor = if (selected) colors.text else colors.onGlassMuted
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale = animateFloatAsState(if (isPressed) PRESSED_SCALE else 1f, spring(Spring.DampingRatioMediumBouncy))

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
        modifier = modifier
            .fillMaxHeight()
            // Без обычной подсветки: она рисует вторую капсулу рядом с плывущей каплей.
            .selectable(selected, interactionSource, indication = null, role = Role.Tab, onClick = onClick)
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            }
            .padding(horizontal = 4.dp),
    ) {
        if (item.icon == null) {
            AiSparkles(Modifier.size(22.dp))
        } else {
            Icon(item.icon, contentDescription = null, Modifier.size(22.dp), tint = contentColor)
        }

        // Таджикское «Интихобшуда» длиннее остальных: ужимаем подпись, а не обрезаем.
        // Нижняя граница в dp, а не в sp: иначе с крупным шрифтом она тоже вырастет.
        val minFontSize = with(LocalDensity.current) { MinLabelSize.toSp() }

        BasicText(
            text = item.label,
            style = AppTheme.typography.tab.copy(color = contentColor, textAlign = TextAlign.Center),
            maxLines = 1,
            overflow = TextOverflow.Clip,
            autoSize = TextAutoSize.StepBased(minFontSize = minFontSize, maxFontSize = 11.sp, stepSize = 0.25.sp),
        )
    }
}
