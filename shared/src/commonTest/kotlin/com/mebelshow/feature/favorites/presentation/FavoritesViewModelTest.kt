package com.mebelshow.feature.favorites.presentation

import com.mebelshow.core.domain.Outcome
import com.mebelshow.core.domain.Page
import com.mebelshow.core.domain.Product
import com.mebelshow.core.presentation.PagedList
import com.mebelshow.core.presentation.UiState
import com.mebelshow.testing.FakeFavorites
import com.mebelshow.testing.FakeProducts
import com.mebelshow.testing.MainDispatcherTest
import com.mebelshow.testing.product
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class FavoritesViewModelTest : MainDispatcherTest() {
    /** Сервер отдаёт найденные товары в своём порядке, а снятых с продажи (id ≥ 900) нет совсем. */
    private val products = FakeProducts { filter, _ ->
        val found = filter.slugs
            .map { it.removePrefix("product-").toLong() }
            .filter { it < 900 }
            .sorted()
            .map { product(it) }

        Outcome.Success(Page(found, nextPage = null, total = found.size))
    }

    @Test
    fun productsKeepTheSavedOrderWithoutRemovedOnes() = runTest {
        val favorites = FakeFavorites("product-3", "product-901", "product-1", "product-2")
        val viewModel = FavoritesViewModel(products, favorites)
        advanceUntilIdle()

        assertEquals(listOf(3L, 1L, 2L), viewModel.shownIds())
        assertEquals(4, viewModel.state.value.savedCount)
        assertEquals(listOf<Int?>(FAVORITES_PAGE_SIZE), products.perPages)
    }

    @Test
    fun removedHeartHidesTheProductWithoutReloading() = runTest {
        val favorites = FakeFavorites("product-1", "product-2")
        val viewModel = FavoritesViewModel(products, favorites)
        advanceUntilIdle()

        favorites.setFavorite("product-1", isFavorite = false)
        advanceUntilIdle()

        assertEquals(listOf(2L), viewModel.shownIds())
        assertEquals(1, products.requests.size)
    }

    @Test
    fun newFavoriteReloadsAndComesFirst() = runTest {
        val favorites = FakeFavorites("product-1")
        val viewModel = FavoritesViewModel(products, favorites)
        advanceUntilIdle()

        favorites.setFavorite("product-5", isFavorite = true)
        advanceUntilIdle()

        assertEquals(listOf(5L, 1L), viewModel.shownIds())
        assertEquals(2, products.requests.size)
    }

    @Test
    fun longListIsLoadedInParts() = runTest {
        val saved = List(FAVORITES_PAGE_SIZE + 10) { "product-${it + 1}" }
        val viewModel = FavoritesViewModel(products, FakeFavorites(*saved.toTypedArray()))
        advanceUntilIdle()
        assertEquals(saved.take(FAVORITES_PAGE_SIZE).toSet(), products.requests.single().first.slugs)

        viewModel.loadMore()
        advanceUntilIdle()

        assertEquals(saved.drop(FAVORITES_PAGE_SIZE).toSet(), products.requests.last().first.slugs)
        assertEquals(saved.size, viewModel.shownIds().size)
    }

    @Test
    fun nothingSavedShowsAnEmptyList() = runTest {
        val viewModel = FavoritesViewModel(products, FakeFavorites())
        advanceUntilIdle()

        assertEquals(emptyList(), viewModel.shownIds())
        // Пустой список у сервера не спрашивают: он вернул бы все товары подряд.
        assertEquals(emptyList(), products.requests)
    }

    private fun FavoritesViewModel.shownIds(): List<Long> {
        val feed = state.value.feed as UiState.Content<PagedList<Product>>

        return feed.value.items.map(Product::id)
    }
}
