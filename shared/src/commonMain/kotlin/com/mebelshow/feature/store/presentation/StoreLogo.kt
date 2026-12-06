package com.mebelshow.feature.store.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import coil3.compose.AsyncImage
import com.mebelshow.core.design.theme.AppShapes
import com.mebelshow.core.design.theme.AppTheme

/** Логотип салона в круге. Без логотипа — первая буква названия, как на сайте. */
@Composable
internal fun StoreLogo(name: String, logoUrl: String?, size: Dp, modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(size).clip(AppShapes.Pill).background(AppTheme.colors.photo),
    ) {
        if (logoUrl == null) {
            Text(name.take(1).uppercase(), style = AppTheme.typography.titleMedium, color = AppTheme.colors.textMuted)
        } else {
            // Название написано рядом: второй раз его озвучивать незачем.
            AsyncImage(logoUrl, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(size))
        }
    }
}
