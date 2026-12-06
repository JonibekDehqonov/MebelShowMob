package com.mebelshow.core.design.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mebelshow.core.design.glass.glassChip
import com.mebelshow.core.design.glass.glassChipSelected
import com.mebelshow.core.design.theme.AppDimens
import com.mebelshow.core.design.theme.AppShapes
import com.mebelshow.core.design.theme.AppTheme

/** Чип, когда выбирают один из нескольких. Выбранный — стекло с оттенком графита. */
@Composable
internal fun CategoryChip(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Chip(
        text = text,
        highlighted = selected,
        action = Modifier.selectable(selected, role = Role.RadioButton, onClick = onClick),
        modifier = modifier,
    )
}

/** Чип, который включают и выключают отдельно от соседних. */
@Composable
internal fun ToggleChip(
    text: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    Chip(
        text = text,
        highlighted = checked,
        action = Modifier.toggleable(checked, role = Role.Checkbox, onValueChange = onCheckedChange),
        modifier = modifier,
        icon = icon,
    )
}

/** Чип-кнопка. [highlighted] — за ней уже что-то выбрано; о выборе должен сказать и [text]. */
@Composable
internal fun ActionChip(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    highlighted: Boolean = false,
) {
    Chip(
        text = text,
        highlighted = highlighted,
        action = Modifier.clickable(role = Role.Button, onClick = onClick),
        modifier = modifier,
        icon = icon,
    )
}

/** Ряд чипов внутри экрана с полями: прокручивается до самого края, а не обрывается у полей. */
@Composable
internal fun ChipRow(modifier: Modifier = Modifier, content: LazyListScope.() -> Unit) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = AppDimens.ScreenPadding),
        modifier = modifier.extendToScreenEdges(),
        content = content,
    )
}

/** Расширяет элемент на поля экрана с обеих сторон. */
internal fun Modifier.extendToScreenEdges() = layout { measurable, constraints ->
    val edge = AppDimens.ScreenPadding.roundToPx()
    val width = constraints.maxWidth + edge * 2
    val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))

    layout(constraints.maxWidth, placeable.height) { placeable.place(-edge, 0) }
}

@Composable
private fun Chip(
    text: String,
    highlighted: Boolean,
    action: Modifier,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    val surface = if (highlighted) {
        Modifier.glassChipSelected(AppShapes.Pill)
    } else {
        Modifier.glassChip(AppShapes.Pill)
    }
    val contentColor = AppTheme.colors.text

    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = AppDimens.ChipHeight)
            .then(surface)
            .clip(AppShapes.Pill)
            .then(action)
            .padding(horizontal = 14.dp, vertical = 6.dp),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, Modifier.size(16.dp), tint = contentColor)
        }
        Text(
            text = text,
            color = contentColor,
            style = AppTheme.typography.chip,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
