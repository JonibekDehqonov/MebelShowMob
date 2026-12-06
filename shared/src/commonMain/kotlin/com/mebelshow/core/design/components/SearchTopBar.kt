package com.mebelshow.core.design.components

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mebelshow.core.design.glass.glass
import com.mebelshow.core.design.icons.AppIcons
import com.mebelshow.core.design.theme.AppDimens
import com.mebelshow.core.design.theme.AppShapes
import com.mebelshow.core.design.theme.AppTheme
import com.mebelshow.resources.Res
import com.mebelshow.resources.choose_city
import com.mebelshow.resources.search_placeholder
import com.mebelshow.resources.selected_city
import org.jetbrains.compose.resources.stringResource

/**
 * Верх экрана: поиск и выбор города. Поиск здесь — кнопка, печатают на экране поиска.
 *
 * @param cityName выбранный город. null — все города.
 */
@Composable
internal fun SearchTopBar(
    cityName: String?,
    onSearchClick: () -> Unit,
    onCityClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
            // Справа меньше: у круглой кнопки уже есть прозрачный край зоны нажатия.
            .padding(start = AppDimens.ScreenPadding, end = AppDimens.ScreenPadding / 2, top = 8.dp, bottom = 8.dp),
    ) {
        SearchField(onSearchClick, Modifier.weight(1f))
        GlassIconButton(
            icon = AppIcons.Pin,
            contentDescription = cityName?.let { stringResource(Res.string.selected_city, it) }
                ?: stringResource(Res.string.choose_city),
            onClick = onCityClick,
            marked = cityName != null,
        )
    }
}

@Composable
private fun SearchField(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val hintColor = AppTheme.colors.onGlassMuted
    val interactionSource = remember { MutableInteractionSource() }

    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .heightIn(min = AppDimens.SearchBarHeight)
            .glass(AppShapes.Pill, interactionSource)
            .clip(AppShapes.Pill)
            .clickable(interactionSource, LocalIndication.current, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Icon(AppIcons.Search, contentDescription = null, Modifier.size(18.dp), tint = hintColor)
        Text(
            text = stringResource(Res.string.search_placeholder),
            color = hintColor,
            style = AppTheme.typography.body,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
