package com.mebelshow.core.design.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.mebelshow.core.design.icons.AppIcons
import com.mebelshow.core.design.theme.AppShapes
import com.mebelshow.core.design.theme.AppTheme

/**
 * Заголовок раздела.
 *
 * @param city город, для которого показан раздел. null — все города.
 * @param action кнопка справа, например [SectionAction].
 */
@Composable
internal fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    city: String? = null,
    action: @Composable () -> Unit = {},
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, Modifier.semantics { heading() }, style = AppTheme.typography.titleMedium)

            if (city != null) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        AppIcons.Pin,
                        contentDescription = null,
                        Modifier.size(12.dp),
                        tint = AppTheme.colors.textMuted,
                    )
                    Text(city, color = AppTheme.colors.textMuted, style = AppTheme.typography.small)
                }
            }
        }

        action()
    }
}

@Composable
internal fun SectionAction(text: String, onClick: () -> Unit) {
    Text(
        text = text,
        color = AppTheme.colors.text,
        style = AppTheme.typography.chip,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(AppShapes.Pill)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    )
}
