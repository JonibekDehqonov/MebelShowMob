package com.mebelshow.feature.store.presentation.list

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mebelshow.core.design.components.EmptyState
import com.mebelshow.core.design.components.MetaItem
import com.mebelshow.core.design.components.SecondaryButton
import com.mebelshow.core.design.components.SectionHeader
import com.mebelshow.core.design.components.surfaceCard
import com.mebelshow.core.design.icons.AppIcons
import com.mebelshow.core.design.theme.AppShapes
import com.mebelshow.core.design.theme.AppTheme
import com.mebelshow.core.presentation.PagedGrid
import com.mebelshow.core.presentation.PagedGridActions
import com.mebelshow.core.presentation.PagedList
import com.mebelshow.core.presentation.UiState
import com.mebelshow.feature.store.domain.Store
import com.mebelshow.feature.store.presentation.StoreLogo
import com.mebelshow.resources.Res
import com.mebelshow.resources.choose_city
import com.mebelshow.resources.products_count
import com.mebelshow.resources.stores_count
import com.mebelshow.resources.stores_empty
import com.mebelshow.resources.tab_stores
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private val LogoSize = 56.dp

/** @param cityName выбранный город. null — все города. */
@Composable
internal fun StoresScreen(
    cityName: String?,
    contentPadding: PaddingValues,
    gridState: LazyGridState,
    onStoreClick: (slug: String) -> Unit,
    onCityClick: () -> Unit,
    viewModel: StoresViewModel = koinViewModel(),
) {
    val feed by viewModel.state.collectAsStateWithLifecycle()

    StoresContent(
        feed = feed,
        cityName = cityName,
        actions = PagedGridActions(viewModel::loadMore, viewModel::retry, viewModel::refresh),
        onStoreClick = onStoreClick,
        onCityClick = onCityClick,
        contentPadding = contentPadding,
        gridState = gridState,
    )
}

@Composable
internal fun StoresContent(
    feed: UiState<PagedList<Store>>,
    cityName: String?,
    actions: PagedGridActions,
    onStoreClick: (slug: String) -> Unit,
    onCityClick: () -> Unit,
    contentPadding: PaddingValues,
    gridState: LazyGridState = rememberLazyGridState(),
) {
    val total = (feed as? UiState.Content)?.value?.total

    PagedGrid(
        feed = feed,
        query = cityName ?: "",
        key = Store::id,
        actions = actions,
        contentPadding = contentPadding,
        gridState = gridState,
        columns = 1,
        emptyState = { modifier ->
            EmptyState(stringResource(Res.string.stores_empty), modifier, icon = AppIcons.Store) {
                // В других городах салоны могут быть.
                if (cityName != null) {
                    SecondaryButton(stringResource(Res.string.choose_city), onCityClick)
                }
            }
        },
        header = {
            SectionHeader(
                title = total?.let { stringResource(Res.string.stores_count, it) } ?: stringResource(Res.string.tab_stores),
                city = cityName,
                modifier = Modifier.padding(vertical = 4.dp),
            )
        },
    ) { store ->
        StoreRow(store, onClick = { onStoreClick(store.slug) })
    }
}

@Composable
private fun StoreRow(store: Store, onClick: () -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.clip(AppShapes.Card).clickable(onClick = onClick).surfaceCard(),
    ) {
        StoreLogo(store.name, store.logoUrl, LogoSize)

        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(store.name, style = AppTheme.typography.cardName, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                store.city?.let { MetaItem(AppIcons.Pin, it) }
                store.productsCount?.let { MetaItem(AppIcons.Sofa, stringResource(Res.string.products_count, it)) }
            }
        }

        Icon(AppIcons.ChevronRight, contentDescription = null, Modifier.size(20.dp), tint = AppTheme.colors.textMuted)
    }
}
