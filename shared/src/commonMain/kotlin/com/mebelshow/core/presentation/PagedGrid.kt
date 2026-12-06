package com.mebelshow.core.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.pullToRefresh
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import com.mebelshow.core.design.components.ErrorState
import com.mebelshow.core.design.components.LoadingState
import com.mebelshow.core.design.theme.AppDimens
import com.mebelshow.core.design.theme.AppTheme

/** За сколько элементов до конца просить следующую страницу: примерно один экран. */
private const val LOAD_MORE_DISTANCE = 6

/** Загрузка, ошибка и пустой список занимают середину экрана, а не прижимаются к шапке. */
private val MessageHeight = 360.dp

@Immutable
internal data class PagedGridActions(
    val onLoadMore: () -> Unit,
    val onRetry: () -> Unit,
    val onRefresh: () -> Unit,
)

/**
 * Бесконечная сетка: сама просит следующую страницу, обновляется, если потянуть
 * вниз, и показывает загрузку и ошибки. Товары, салоны — что угодно постраничное.
 *
 * @param query что показано: фильтр, город. Сменился — список снова с начала.
 * @param header прокручивается вместе со списком. Это один элемент сетки, и он есть
 * всегда: то, что загрузится в нём позже списка, сдвинет его вниз. Появись оно
 * отдельным элементом, сетка осталась бы на списке, а оно — выше края экрана.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun <T> PagedGrid(
    feed: UiState<PagedList<T>>,
    query: Any,
    key: (T) -> Any,
    actions: PagedGridActions,
    contentPadding: PaddingValues,
    gridState: LazyGridState,
    emptyState: @Composable (Modifier) -> Unit,
    columns: Int = 2,
    header: @Composable () -> Unit = {},
    item: @Composable (T) -> Unit,
) {
    val list = (feed as? UiState.Content)?.value
    val isRefreshing = list?.isRefreshing == true
    val pullState = rememberPullToRefreshState()
    val direction = LocalLayoutDirection.current

    ListEffects(feed, query, gridState, actions.onLoadMore)

    Box(
        Modifier
            .fillMaxSize()
            .pullToRefresh(isRefreshing, pullState, enabled = list != null, onRefresh = actions.onRefresh),
    ) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            state = gridState,
            horizontalArrangement = Arrangement.spacedBy(AppDimens.GridGap),
            verticalArrangement = Arrangement.spacedBy(AppDimens.GridGap),
            contentPadding = PaddingValues(
                start = contentPadding.calculateStartPadding(direction) + AppDimens.ScreenPadding,
                end = contentPadding.calculateEndPadding(direction) + AppDimens.ScreenPadding,
                top = contentPadding.calculateTopPadding(),
                bottom = contentPadding.calculateBottomPadding(),
            ),
            modifier = Modifier.fillMaxSize(),
        ) {
            fullWidth("header", header)

            when (feed) {
                UiState.Loading -> message { LoadingState(it) }
                is UiState.Error -> message { ErrorState(feed.error, actions.onRetry, it) }
                is UiState.Content -> content(feed.value, key, actions, emptyState, item)
            }
        }

        PullToRefreshDefaults.Indicator(
            state = pullState,
            isRefreshing = isRefreshing,
            containerColor = AppTheme.colors.surface,
            color = AppTheme.colors.accent,
            // Иначе индикатор спрячется под верхней панелью.
            modifier = Modifier.align(Alignment.TopCenter).padding(top = contentPadding.calculateTopPadding()),
        )
    }
}

/** Строка сетки во всю ширину. */
private fun LazyGridScope.fullWidth(key: Any, content: @Composable () -> Unit) {
    item(key = key, span = { GridItemSpan(maxLineSpan) }, contentType = key) { content() }
}

@Composable
private fun <T> ListEffects(
    feed: UiState<PagedList<T>>,
    query: Any,
    gridState: LazyGridState,
    onLoadMore: () -> Unit,
) {
    val itemCount = (feed as? UiState.Content)?.value?.items?.size ?: 0
    val isNearEnd by remember(gridState, itemCount) {
        derivedStateOf {
            val layout = gridState.layoutInfo
            val lastVisible = layout.visibleItemsInfo.lastOrNull()?.index ?: -1
            // Новые элементы могли ещё не разложиться: конец прежнего, короткого списка не в счёт.
            val isUpToDate = layout.totalItemsCount > itemCount

            isUpToDate && lastVisible >= layout.totalItemsCount - LOAD_MORE_DISTANCE
        }
    }

    // feed в ключах: после загрузки страницы конец списка может всё ещё быть рядом.
    LaunchedEffect(isNearEnd, feed) {
        if (isNearEnd) onLoadMore()
    }

    // Новый фильтр или город: прежнее место в списке больше ничего не значит.
    // Ждать показа загрузки нельзя: быстрый ответ придёт раньше, чем её нарисуют.
    var shownQuery by remember { mutableStateOf(query) }
    LaunchedEffect(query) {
        if (query != shownQuery) {
            shownQuery = query
            gridState.scrollToItem(0)
        }
    }
}

private fun LazyGridScope.message(content: @Composable (Modifier) -> Unit) {
    fullWidth("message") { content(Modifier.heightIn(min = MessageHeight)) }
}

private fun <T> LazyGridScope.content(
    list: PagedList<T>,
    key: (T) -> Any,
    actions: PagedGridActions,
    emptyState: @Composable (Modifier) -> Unit,
    item: @Composable (T) -> Unit,
) {
    list.refreshError?.let { error ->
        fullWidth("refresh-error") { ErrorState(error, actions.onRefresh) }
    }

    if (list.items.isEmpty()) {
        message(emptyState)
    }

    items(list.items, key = key, contentType = { "item" }) { item(it) }

    when (val tail = list.tail) {
        // Место под индикатор занято заранее, чтобы список не прыгал.
        PagedTail.HasMore, PagedTail.Loading -> fullWidth("tail") { LoadingState(Modifier.padding(16.dp)) }
        is PagedTail.Failed -> fullWidth("tail") { ErrorState(tail.error, actions.onRetry) }
        PagedTail.End -> Unit
    }
}
