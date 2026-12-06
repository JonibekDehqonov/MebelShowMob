package com.mebelshow.app.main

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateSetOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.mebelshow.core.design.components.AppBottomBar
import com.mebelshow.core.design.components.BottomBarItem
import com.mebelshow.core.design.components.SearchTopBar
import com.mebelshow.core.design.glass.GlassScaffold
import com.mebelshow.resources.Res
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/**
 * Каркас с поиском и нижней панелью. Повторное нажатие на раздел прокручивает
 * его к началу, «Назад» из любого раздела ведёт на главную.
 *
 * @param cityName выбранный город. null — все города.
 */
@Composable
internal fun MainScreen(
    selected: MainTab,
    onSelect: (MainTab) -> Unit,
    cityName: String?,
    onSearchClick: () -> Unit,
    onCityClick: () -> Unit,
    home: @Composable (PaddingValues, LazyGridState) -> Unit,
    catalog: @Composable (PaddingValues, LazyGridState) -> Unit,
    assistant: @Composable (PaddingValues) -> Unit,
    stores: @Composable (PaddingValues, LazyGridState) -> Unit,
    favorites: @Composable (PaddingValues, LazyGridState) -> Unit,
) {
    val gridStates = MainTab.entries.associateWith { rememberLazyGridState() }
    val scope = rememberCoroutineScope()

    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = selected != MainTab.Home,
        onBackCompleted = { onSelect(MainTab.Home) },
    )

    GlassScaffold(
        topBar = { SearchTopBar(cityName, onSearchClick = onSearchClick, onCityClick = onCityClick) },
        bottomBar = {
            AppBottomBar(
                items = MainTab.entries.map { BottomBarItem(stringResource(it.label), it.icon) },
                selectedIndex = selected.ordinal,
                onSelect = { index ->
                    val tab = MainTab.entries[index]

                    if (tab == selected) {
                        scope.launch { gridStates.getValue(tab).animateScrollToItem(0) }
                    } else {
                        onSelect(tab)
                    }
                },
            )
        },
    ) { padding ->
        Tabs(selected) { tab ->
            when (tab) {
                MainTab.Home -> home(padding, gridStates.getValue(tab))
                MainTab.Catalog -> catalog(padding, gridStates.getValue(tab))
                MainTab.Stores -> stores(padding, gridStates.getValue(tab))
                MainTab.Favorites -> favorites(padding, gridStates.getValue(tab))
                MainTab.Assistant -> assistant(padding)
            }
        }
    }
}

/**
 * Открытые разделы не удаляются, а прячутся: вернуться в них можно сразу
 * и на то же место. Ещё не открытые не создаются.
 */
@Composable
private fun Tabs(selected: MainTab, content: @Composable (MainTab) -> Unit) {
    val opened = remember { mutableStateSetOf<MainTab>() }

    LaunchedEffect(selected) { opened += selected }

    MainTab.entries.filter { it == selected || it in opened }.forEach { tab ->
        key(tab) {
            Box(if (tab == selected) Modifier else Modifier.hidden()) { content(tab) }
        }
    }
}

/** Спрятанное не рисуется, не нажимается и не читается вслух, но остаётся в памяти. */
private fun Modifier.hidden() = clearAndSetSemantics {}.layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)

    // Размер есть, а place не вызван: на экран содержимое не попадает.
    layout(placeable.width, placeable.height) {}
}
