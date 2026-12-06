package com.mebelshow.core.design.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.mebelshow.core.design.glass.glass
import com.mebelshow.core.design.icons.AppIcons
import com.mebelshow.core.design.theme.AppShapes
import com.mebelshow.core.design.theme.AppTheme
import com.mebelshow.resources.Res
import com.mebelshow.resources.offline_banner
import org.jetbrains.compose.resources.stringResource

/** Есть ли интернет. Задаёт корень приложения; без него считаем, что есть. */
val LocalIsOnline = compositionLocalOf { true }

/** Плашка «Нет интернета»: всё, что уже загружено, остаётся на экране. */
@Composable
internal fun OfflineBanner(modifier: Modifier = Modifier) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .glass(AppShapes.Pill)
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
    ) {
        Icon(AppIcons.WifiOff, contentDescription = null, Modifier.size(18.dp), tint = AppTheme.colors.text)
        Text(stringResource(Res.string.offline_banner), style = AppTheme.typography.chip)
    }
}
