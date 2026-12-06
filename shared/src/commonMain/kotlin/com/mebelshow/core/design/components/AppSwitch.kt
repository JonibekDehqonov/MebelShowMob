package com.mebelshow.core.design.components

import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.mebelshow.core.design.theme.AppTheme

/**
 * Переключатель в цветах приложения: у Material выключенный — сиреневый.
 * Нажимается обычно вся строка, поэтому [onCheckedChange] может быть null.
 */
@Composable
internal fun AppSwitch(checked: Boolean, onCheckedChange: ((Boolean) -> Unit)?, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors

    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        colors = SwitchDefaults.colors(
            checkedThumbColor = colors.onAccent,
            checkedTrackColor = colors.accent,
            checkedBorderColor = colors.accent,
            uncheckedThumbColor = colors.textMuted,
            uncheckedTrackColor = colors.surface,
            uncheckedBorderColor = colors.textMuted,
        ),
    )
}
