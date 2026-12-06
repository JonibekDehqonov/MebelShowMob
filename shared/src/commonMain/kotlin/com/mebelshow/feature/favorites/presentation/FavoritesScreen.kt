package com.mebelshow.feature.favorites.presentation

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mebelshow.core.design.components.EmptyState
import com.mebelshow.core.design.components.SecondaryButton
import com.mebelshow.core.design.components.SectionHeader
import com.mebelshow.core.design.icons.AppIcons
import com.mebelshow.core.presentation.FavoriteMarks
import com.mebelshow.core.presentation.ProductGrid
import com.mebelshow.core.presentation.ProductGridActions
import com.mebelshow.resources.Res
import com.mebelshow.resources.favorites_count
import com.mebelshow.resources.favorites_empty
import com.mebelshow.resources.favorites_empty_hint
import com.mebelshow.resources.go_to_catalog
import com.mebelshow.resources.tab_favorites
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun FavoritesScreen(
    contentPadding: PaddingValues,
    gridState: LazyGridState,
    favorites: FavoriteMarks,
    onProductClick: (slug: String) -> Unit,
    onOpenCatalog: () -> Unit,
    viewModel: FavoritesViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    FavoritesContent(
        state = state,
        favorites = favorites.slugs,
        actions = ProductGridActions(
            onProductClick = { onProductClick(it.slug) },
            onFavoriteChange = favorites.onChange,
            onLoadMore = viewModel::loadMore,
            onRetry = viewModel::retry,
            onRefresh = viewModel::refresh,
        ),
        onOpenCatalog = onOpenCatalog,
        contentPadding = contentPadding,
        gridState = gridState,
    )
}

@Composable
internal fun FavoritesContent(
    state: FavoritesUiState,
    favorites: Set<String>,
    actions: ProductGridActions,
    onOpenCatalog: () -> Unit,
    contentPadding: PaddingValues,
    gridState: LazyGridState = rememberLazyGridState(),
) {
    ProductGrid(
        feed = state.feed,
        // Порядок задаёт сам список: прокрутку к началу при изменениях не трогаем.
        query = Unit,
        favorites = favorites,
        actions = actions,
        contentPadding = contentPadding,
        gridState = gridState,
        emptyState = { modifier ->
            EmptyState(
                title = stringResource(Res.string.favorites_empty),
                modifier = modifier,
                icon = AppIcons.Heart,
                hint = stringResource(Res.string.favorites_empty_hint),
            ) {
                SecondaryButton(stringResource(Res.string.go_to_catalog), onOpenCatalog)
            }
        },
    ) {
        SectionHeader(
            title = if (state.savedCount > 0) {
                stringResource(Res.string.favorites_count, state.savedCount)
            } else {
                stringResource(Res.string.tab_favorites)
            },
            modifier = Modifier.padding(top = 4.dp, bottom = 4.dp),
        )
    }
}
