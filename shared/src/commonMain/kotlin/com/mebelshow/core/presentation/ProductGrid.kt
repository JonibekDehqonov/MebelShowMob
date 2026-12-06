package com.mebelshow.core.presentation

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import com.mebelshow.core.design.components.ProductCard
import com.mebelshow.core.design.components.ProductCardUi
import com.mebelshow.core.domain.Product

@Immutable
internal data class ProductGridActions(
    val onProductClick: (Product) -> Unit,
    val onFavoriteChange: (Product, Boolean) -> Unit,
    val onLoadMore: () -> Unit,
    val onRetry: () -> Unit,
    val onRefresh: () -> Unit,
)

/**
 * Бесконечная сетка товаров по две в ряд, с сердечками.
 *
 * @param favorites slug товаров в избранном.
 */
@Composable
internal fun ProductGrid(
    feed: UiState<PagedList<Product>>,
    query: Any,
    favorites: Set<String>,
    actions: ProductGridActions,
    contentPadding: PaddingValues,
    gridState: LazyGridState,
    emptyState: @Composable (Modifier) -> Unit,
    header: @Composable () -> Unit,
) {
    PagedGrid(
        feed = feed,
        query = query,
        key = Product::id,
        actions = PagedGridActions(actions.onLoadMore, actions.onRetry, actions.onRefresh),
        contentPadding = contentPadding,
        gridState = gridState,
        emptyState = emptyState,
        header = header,
    ) { product ->
        ProductItem(product, product.slug in favorites, actions.onProductClick, actions.onFavoriteChange)
    }
}

@Composable
internal fun ProductItem(
    product: Product,
    isFavorite: Boolean,
    onClick: (Product) -> Unit,
    onFavoriteChange: (Product, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    ProductCard(
        product = ProductCardUi(
            id = product.id,
            name = product.name,
            imageUrl = product.imageUrl,
            price = product.price.text,
            oldPrice = product.price.discount?.oldPriceText,
            discountPercent = product.price.discount?.percent,
            city = product.city,
        ),
        onClick = { onClick(product) },
        modifier = modifier,
        isFavorite = isFavorite,
        onFavoriteChange = { onFavoriteChange(product, it) },
    )
}
