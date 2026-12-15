package com.mebelshow.feature.catalog.presentation.home

import com.mebelshow.core.domain.AppError
import com.mebelshow.core.domain.Outcome
import com.mebelshow.core.domain.Page
import com.mebelshow.core.presentation.UiState
import com.mebelshow.feature.catalog.application.DropMissingFiltersUseCase
import com.mebelshow.feature.catalog.application.GetTopCategoriesUseCase
import com.mebelshow.feature.catalog.presentation.CatalogFilter
import com.mebelshow.core.domain.Product
import com.mebelshow.feature.product.domain.ProductFilter
import com.mebelshow.feature.product.domain.ProductSort
import com.mebelshow.testing.FakeCatalog
import com.mebelshow.testing.FakeCityChoice
import com.mebelshow.testing.FakeProducts
import com.mebelshow.testing.MainDispatcherTest
import com.mebelshow.testing.category
import com.mebelshow.testing.city
import com.mebelshow.testing.product
import com.mebelshow.testing.productPage
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest : MainDispatcherTest() {
    private val sofas = category("sofas", id = 1)
    private val discounted = product(id = 500)
    private val offline = Outcome.Failure(AppError.Offline)

    private val catalog = FakeCatalog(categories = Outcome.Success(listOf(sofas)))
    private val cityChoice = FakeCityChoice()
    private val catalogFilter = CatalogFilter()
    private val products = FakeProducts { filter, page ->
        if (filter.onlyDiscounted) discounts() else productPage(page, lastPage = 3)
    }

    @Test
    fun everythingIsLoadedOnStart() = runTest {
        catalog.categories = Outcome.Success(listOf(sofas, category("corner", id = 2, parentId = 1)))
        val viewModel = viewModel()
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(listOf(sofas), state.categories)
        assertEquals(listOf(discounted), state.discounts)
        assertEquals(20, assertIs<UiState.Content<*>>(state.feed).let { viewModel.feedSize() })
        // Каждый список запрошен один раз, а не заново после загрузки сохранённого города.
        assertEquals(2, products.requests.size)
        assertTrue(products.requests.any { (filter, _) -> filter == ProductFilter(sort = ProductSort.Recommended) })
    }

    @Test
    fun cityAndCategoryLimitTheFeed() = runTest {
        cityChoice.choose("khujand")
        val viewModel = viewModel()
        advanceUntilIdle()
        assertEquals(setOf("khujand"), feedRequests().last().cities)
        assertEquals(setOf("khujand"), discountRequests().single().cities)

        viewModel.selectCategory("sofas")
        advanceUntilIdle()
        assertEquals(setOf("sofas"), feedRequests().last().categories)
        assertEquals(setOf("khujand"), feedRequests().last().cities)

        cityChoice.choose(null)
        advanceUntilIdle()
        assertEquals(emptySet(), feedRequests().last().cities)
        assertEquals(emptySet(), discountRequests().last().cities)
    }

    @Test
    fun discountsOfThePreviousCityAreHidden() = runTest {
        val viewModel = viewModel()
        advanceUntilIdle()
        assertEquals(listOf(discounted), viewModel.state.value.discounts)

        products.answer = { _, _ -> offline }
        cityChoice.choose("khujand")
        advanceUntilIdle()

        assertEquals(emptyList(), viewModel.state.value.discounts)
    }

    @Test
    fun retryLoadsEverythingThatIsMissing() = runTest {
        val answer = products.answer
        catalog.categories = offline
        products.answer = { _, _ -> offline }
        val viewModel = viewModel()
        advanceUntilIdle()
        assertEquals(HomeUiState(feed = UiState.Error(AppError.Offline)), viewModel.state.value)

        catalog.categories = Outcome.Success(listOf(sofas))
        products.answer = answer
        viewModel.retry()
        advanceUntilIdle()

        assertEquals(listOf(sofas), viewModel.state.value.categories)
        assertEquals(listOf(discounted), viewModel.state.value.discounts)
        assertEquals(20, viewModel.feedSize())
    }

    @Test
    fun refreshUpdatesCategoriesAndDiscountsToo() = runTest {
        val viewModel = viewModel()
        advanceUntilIdle()
        viewModel.loadMore()
        advanceUntilIdle()
        assertEquals(40, viewModel.feedSize())

        val beds = category("beds", id = 3)
        catalog.freshCategories = Outcome.Success(listOf(beds))
        viewModel.refresh()
        advanceUntilIdle()

        assertEquals(listOf(beds), viewModel.state.value.categories)
        assertEquals(20, viewModel.feedSize())
        assertEquals(2, discountRequests().size)
    }

    @Test
    fun categoryThatRanOutOfProductsIsDeselectedAfterRefresh() = runTest {
        val viewModel = viewModel()
        viewModel.selectCategory("sofas")
        advanceUntilIdle()

        catalog.freshCategories = Outcome.Success(listOf(category("beds", id = 3)))
        viewModel.refresh()
        advanceUntilIdle()

        assertEquals(null, viewModel.state.value.selectedCategory)
        assertEquals(emptySet(), feedRequests().last().categories)
    }

    @Test
    fun discountsOpenInTheCatalogWithoutItsOldFilter() = runTest {
        catalogFilter.set(ProductFilter(material = "Дуб"))

        viewModel().showDiscountsInCatalog()

        assertEquals(
            ProductFilter(onlyDiscounted = true, sort = ProductSort.Discount),
            catalogFilter.value.value,
        )
    }

    @Test
    fun categoryRemovedOnTheSiteIsDeselected() = runTest {
        val answer = products.answer
        products.answer = { filter, page ->
            if ("sofas" in filter.categories) Outcome.Failure(AppError.InvalidRequest) else answer(filter, page)
        }
        catalog.freshCategories = Outcome.Success(emptyList())
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.selectCategory("sofas")
        advanceUntilIdle()

        assertEquals(null, viewModel.state.value.selectedCategory)
        assertEquals(20, viewModel.feedSize())
    }

    @Test
    fun savedCityRemovedOnTheSiteIsReset() = runTest {
        val answer = products.answer
        products.answer = { filter, page ->
            if (filter.cities.isNotEmpty()) Outcome.Failure(AppError.InvalidRequest) else answer(filter, page)
        }
        catalog.freshCities = Outcome.Success(listOf(city("dushanbe")))
        cityChoice.choose("khujand")

        val viewModel = viewModel()
        advanceUntilIdle()

        assertEquals(null, cityChoice.slug.value)
        assertEquals(20, viewModel.feedSize())
        assertEquals(listOf(discounted), viewModel.state.value.discounts)
    }

    private fun viewModel() = HomeViewModel(
        getTopCategories = GetTopCategoriesUseCase(catalog),
        products = products,
        dropMissingFilters = DropMissingFiltersUseCase(catalog, cityChoice),
        cityChoice = cityChoice,
        catalogFilter = catalogFilter,
    )

    private fun discounts(): Outcome<Page<Product>> =
        Outcome.Success(Page(listOf(discounted), nextPage = null, total = 1))

    private fun feedRequests() = products.requests.map { it.first }.filterNot { it.onlyDiscounted }

    private fun discountRequests() = products.requests.map { it.first }.filter { it.onlyDiscounted }

    private fun HomeViewModel.feedSize() = (state.value.feed as UiState.Content).value.items.size
}
