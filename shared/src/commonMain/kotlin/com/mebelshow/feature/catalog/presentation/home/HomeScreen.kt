package com.mebelshow.feature.catalog.presentation.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mebelshow.core.design.components.CategoryChip
import com.mebelshow.core.design.components.ChipRow
import com.mebelshow.core.design.components.EmptyState
import com.mebelshow.core.design.components.SecondaryButton
import com.mebelshow.core.design.components.SectionAction
import com.mebelshow.core.design.components.SectionHeader
import com.mebelshow.core.design.components.extendToScreenEdges
import com.mebelshow.core.design.theme.AppDimens
import com.mebelshow.feature.catalog.domain.Category
import com.mebelshow.core.presentation.FavoriteMarks
import com.mebelshow.core.presentation.ProductGrid
import com.mebelshow.core.presentation.ProductGridActions
import com.mebelshow.core.presentation.ProductItem
import com.mebelshow.core.domain.Product
import com.mebelshow.resources.Res
import com.mebelshow.resources.all
import com.mebelshow.resources.choose_city
import com.mebelshow.resources.discounts
import com.mebelshow.resources.nothing_found
import com.mebelshow.resources.sort_recommended
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private val DiscountCardWidth = 150.dp

/** @param cityName выбранный город. null — все города. */
@Composable
internal fun HomeScreen(
    cityName: String?,
    contentPadding: PaddingValues,
    gridState: LazyGridState,
    onProductClick: (slug: String) -> Unit,
    onCityClick: () -> Unit,
    onOpenCatalog: () -> Unit,
    favorites: FavoriteMarks,
    viewModel: HomeViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    HomeContent(
        state = state,
        cityName = cityName,
        favorites = favorites.slugs,
        actions = ProductGridActions(
            onProductClick = { onProductClick(it.slug) },
            onFavoriteChange = favorites.onChange,
            onLoadMore = viewModel::loadMore,
            onRetry = viewModel::retry,
            onRefresh = viewModel::refresh,
        ),
        onCategorySelect = viewModel::selectCategory,
        onAllDiscountsClick = {
            viewModel.showDiscountsInCatalog()
            onOpenCatalog()
        },
        onCityClick = onCityClick,
        contentPadding = contentPadding,
        gridState = gridState,
    )
}

@Composable
internal fun HomeContent(
    state: HomeUiState,
    cityName: String?,
    actions: ProductGridActions,
    onCategorySelect: (String?) -> Unit,
    onAllDiscountsClick: () -> Unit,
    onCityClick: () -> Unit,
    contentPadding: PaddingValues,
    gridState: LazyGridState = rememberLazyGridState(),
    favorites: Set<String> = emptySet(),
) {
    val selected = state.categories.find { it.slug == state.selectedCategory }

    ProductGrid(
        feed = state.feed,
        query = state.selectedCategory to cityName,
        favorites = favorites,
        actions = actions,
        contentPadding = contentPadding,
        gridState = gridState,
        emptyState = { modifier ->
            EmptyState(stringResource(Res.string.nothing_found), modifier) {
                // В других городах такие товары могут быть.
                if (cityName != null) {
                    SecondaryButton(stringResource(Res.string.choose_city), onCityClick)
                }
            }
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(AppDimens.GridGap)) {
            if (state.categories.isNotEmpty()) {
                Categories(state.categories, state.selectedCategory, onCategorySelect)
            }
            // Выбрали категорию — скидки из всех остальных уже не нужны.
            if (state.selectedCategory == null && state.discounts.isNotEmpty()) {
                Discounts(state.discounts, favorites, actions, onAllDiscountsClick)
            }
            SectionHeader(
                title = selected?.name ?: stringResource(Res.string.sort_recommended),
                city = cityName,
                modifier = Modifier.padding(vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun Categories(categories: List<Category>, selectedSlug: String?, onSelect: (String?) -> Unit) {
    ChipRow {
        item {
            CategoryChip(
                text = stringResource(Res.string.all),
                selected = selectedSlug == null,
                onClick = { onSelect(null) },
            )
        }
        items(categories, key = Category::id) { category ->
            CategoryChip(
                text = category.name,
                selected = category.slug == selectedSlug,
                onClick = { onSelect(category.slug) },
            )
        }
    }
}

@Composable
private fun Discounts(
    products: List<Product>,
    favorites: Set<String>,
    actions: ProductGridActions,
    onAllClick: () -> Unit,
) {
    Column {
        SectionHeader(stringResource(Res.string.discounts)) {
            SectionAction(stringResource(Res.string.all), onAllClick)
        }
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(AppDimens.GridGap),
            contentPadding = PaddingValues(horizontal = AppDimens.ScreenPadding),
            modifier = Modifier.extendToScreenEdges(),
        ) {
            items(products, key = Product::id) { product ->
                ProductItem(
                    product = product,
                    isFavorite = product.slug in favorites,
                    onClick = actions.onProductClick,
                    onFavoriteChange = actions.onFavoriteChange,
                    modifier = Modifier.width(DiscountCardWidth),
                )
            }
        }
    }
}
