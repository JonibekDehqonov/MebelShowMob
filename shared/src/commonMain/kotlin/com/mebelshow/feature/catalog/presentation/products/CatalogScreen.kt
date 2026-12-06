package com.mebelshow.feature.catalog.presentation.products

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mebelshow.core.design.components.ActionChip
import com.mebelshow.core.design.components.ChipRow
import com.mebelshow.core.design.components.EmptyState
import com.mebelshow.core.design.components.SecondaryButton
import com.mebelshow.core.design.components.SectionHeader
import com.mebelshow.core.design.components.ToggleChip
import com.mebelshow.core.design.icons.AppIcons
import com.mebelshow.core.presentation.UiState
import com.mebelshow.core.presentation.FavoriteMarks
import com.mebelshow.core.presentation.ProductGrid
import com.mebelshow.core.presentation.ProductGridActions
import com.mebelshow.feature.catalog.presentation.activeCount
import com.mebelshow.feature.product.domain.ProductFilter
import com.mebelshow.resources.Res
import com.mebelshow.resources.choose_city
import com.mebelshow.resources.discounts
import com.mebelshow.resources.filter
import com.mebelshow.resources.filter_with_count
import com.mebelshow.resources.nothing_found
import com.mebelshow.resources.nothing_found_hint
import com.mebelshow.resources.products_count
import com.mebelshow.resources.reset
import com.mebelshow.resources.reset_all
import com.mebelshow.resources.tab_catalog
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private enum class CatalogSheet { Filter, Sort }

/** @param cityName выбранный город. null — все города. */
@Composable
internal fun CatalogScreen(
    cityName: String?,
    contentPadding: PaddingValues,
    gridState: LazyGridState,
    onProductClick: (slug: String) -> Unit,
    onCityClick: () -> Unit,
    favorites: FavoriteMarks,
    viewModel: CatalogViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var openSheet by rememberSaveable { mutableStateOf<CatalogSheet?>(null) }

    CatalogContent(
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
        controls = CatalogControls(
            onFilterClick = { openSheet = CatalogSheet.Filter },
            onSortClick = { openSheet = CatalogSheet.Sort },
            onDiscountedChange = viewModel::showOnlyDiscounted,
            onClear = viewModel::clearFilter,
            onCityClick = onCityClick,
        ),
        contentPadding = contentPadding,
        gridState = gridState,
    )

    when (openSheet) {
        CatalogSheet.Filter -> FilterSheet(
            filter = state.filter,
            choices = state.choices,
            onLoadChoices = viewModel::loadChoices,
            onApply = viewModel::applyFilter,
            onDismiss = { openSheet = null },
        )
        CatalogSheet.Sort -> SortSheet(
            selected = state.filter.sort,
            onChoose = viewModel::sortBy,
            onDismiss = { openSheet = null },
        )
        null -> Unit
    }
}

internal data class CatalogControls(
    val onFilterClick: () -> Unit,
    val onSortClick: () -> Unit,
    val onDiscountedChange: (Boolean) -> Unit,
    val onClear: () -> Unit,
    val onCityClick: () -> Unit,
)

@Composable
internal fun CatalogContent(
    state: CatalogUiState,
    cityName: String?,
    actions: ProductGridActions,
    controls: CatalogControls,
    contentPadding: PaddingValues,
    gridState: LazyGridState = rememberLazyGridState(),
    favorites: Set<String> = emptySet(),
) {
    val total = (state.feed as? UiState.Content)?.value?.total

    ProductGrid(
        feed = state.feed,
        query = state.filter to cityName,
        favorites = favorites,
        actions = actions,
        contentPadding = contentPadding,
        gridState = gridState,
        emptyState = { modifier -> NothingFound(state.filter, cityName, controls, modifier) },
    ) {
        Column {
            SectionHeader(
                title = total?.let { stringResource(Res.string.products_count, it) }
                    ?: stringResource(Res.string.tab_catalog),
                city = cityName,
                modifier = Modifier.padding(top = 4.dp),
            )
            Controls(state.filter, controls)
        }
    }
}

@Composable
private fun Controls(filter: ProductFilter, controls: CatalogControls) {
    val activeCount = filter.activeCount

    ChipRow {
        item {
            ActionChip(
                text = if (activeCount == 0) {
                    stringResource(Res.string.filter)
                } else {
                    stringResource(Res.string.filter_with_count, activeCount)
                },
                icon = AppIcons.Filter,
                highlighted = activeCount > 0,
                onClick = controls.onFilterClick,
            )
        }
        item {
            ActionChip(
                text = stringResource(filter.sort.label),
                icon = AppIcons.Sort,
                onClick = controls.onSortClick,
            )
        }
        item {
            ToggleChip(
                text = stringResource(Res.string.discounts),
                icon = AppIcons.Percent,
                checked = filter.onlyDiscounted,
                onCheckedChange = controls.onDiscountedChange,
            )
        }
        if (activeCount > 0) {
            item {
                ActionChip(
                    text = stringResource(Res.string.reset),
                    icon = AppIcons.Close,
                    onClick = controls.onClear,
                )
            }
        }
    }
}

@Composable
private fun NothingFound(
    filter: ProductFilter,
    cityName: String?,
    controls: CatalogControls,
    modifier: Modifier = Modifier,
) {
    val hasFilter = filter.activeCount > 0

    EmptyState(
        title = stringResource(Res.string.nothing_found),
        hint = if (hasFilter) stringResource(Res.string.nothing_found_hint) else null,
        modifier = modifier,
    ) {
        if (hasFilter) {
            SecondaryButton(stringResource(Res.string.reset_all), controls.onClear)
        }
        // В других городах такие товары могут быть.
        if (cityName != null) {
            SecondaryButton(stringResource(Res.string.choose_city), controls.onCityClick)
        }
    }
}
