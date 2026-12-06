package com.mebelshow.feature.favorites.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mebelshow.core.domain.Outcome
import com.mebelshow.core.domain.Page
import com.mebelshow.core.domain.Product
import com.mebelshow.core.domain.map
import com.mebelshow.core.presentation.PagedList
import com.mebelshow.core.presentation.Pager
import com.mebelshow.core.presentation.UiState
import com.mebelshow.feature.favorites.domain.FavoriteProducts
import com.mebelshow.feature.product.domain.ProductFilter
import com.mebelshow.feature.product.domain.ProductRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Больше сервер на одной странице не отдаёт. */
internal const val FAVORITES_PAGE_SIZE = 50

data class FavoritesUiState(
    val feed: UiState<PagedList<Product>> = UiState.Loading,
    /** Сколько товаров сохранено, даже если часть из них уже сняли с продажи. */
    val savedCount: Int = 0,
)

/**
 * Раздел «Избранное». Товары приходят с сервера по сохранённым slug и стоят
 * в том же порядке: последние сохранённые сверху.
 */
class FavoritesViewModel(
    private val products: ProductRepository,
    favorites: FavoriteProducts,
) : ViewModel() {
    private val feed = Pager(viewModelScope, Product::id, ::loadPage)

    /** Список, который сейчас загружен с сервера. */
    private var loaded: List<String>? = null

    val state: StateFlow<FavoritesUiState> = combine(feed.state, favorites.slugs) { feed, slugs ->
        FavoritesUiState(feed.keepOnly(slugs.toSet()), slugs.size)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, FavoritesUiState())

    init {
        viewModelScope.launch {
            favorites.slugs.collect { slugs ->
                // Сердечко сняли — товар просто пропадает с экрана, без новой загрузки.
                // Добавили новое — список загружается заново, чтобы оно встало первым.
                if (loaded?.containsAll(slugs) != true) {
                    loaded = slugs
                    feed.show(slugs)
                }
            }
        }
    }

    fun loadMore() = feed.loadMore()

    fun retry() = feed.retry()

    fun refresh() = feed.refresh()

    private suspend fun loadPage(slugs: List<String>, page: Int): Outcome<Page<Product>> {
        val chunks = slugs.chunked(FAVORITES_PAGE_SIZE)
        val chunk = chunks.getOrNull(page - 1)
            ?: return Outcome.Success(Page(emptyList(), nextPage = null, total = 0))

        return products.products(ProductFilter(slugs = chunk.toSet()), perPage = FAVORITES_PAGE_SIZE).map { found ->
            val bySlug = found.items.associateBy(Product::slug)

            Page(
                // Снятых с продажи сервер не вернёт: их просто нет на экране.
                items = chunk.mapNotNull(bySlug::get),
                nextPage = (page + 1).takeIf { it <= chunks.size },
                total = slugs.size,
            )
        }
    }
}

private fun UiState<PagedList<Product>>.keepOnly(slugs: Set<String>): UiState<PagedList<Product>> =
    if (this is UiState.Content) UiState.Content(value.copy(items = value.items.filter { it.slug in slugs })) else this
