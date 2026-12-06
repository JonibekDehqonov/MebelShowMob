package com.mebelshow.feature.catalog.presentation.products

import com.mebelshow.core.domain.AppError
import com.mebelshow.core.domain.Outcome
import com.mebelshow.core.presentation.UiState
import com.mebelshow.feature.catalog.application.DropMissingFiltersUseCase
import com.mebelshow.feature.catalog.application.GetTopCategoriesUseCase
import com.mebelshow.feature.catalog.domain.FilterOptions
import com.mebelshow.feature.catalog.presentation.CatalogFilter
import com.mebelshow.feature.catalog.presentation.activeCount
import com.mebelshow.feature.product.domain.ProductFilter
import com.mebelshow.feature.product.domain.ProductSort
import com.mebelshow.testing.FakeCatalog
import com.mebelshow.testing.FakeCityChoice
import com.mebelshow.testing.FakeProducts
import com.mebelshow.testing.MainDispatcherTest
import com.mebelshow.testing.category
import com.mebelshow.testing.productPage
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class CatalogViewModelTest : MainDispatcherTest() {
    private val sofas = category("sofas")
    private val beds = category("beds")
    private val options = FilterOptions(materials = listOf("Дуб"), colors = emptyList(), prices = null)

    private val catalog = FakeCatalog(Outcome.Success(listOf(sofas, beds)), options = Outcome.Success(options))
    private val cityChoice = FakeCityChoice()
    private val filter = CatalogFilter()
    private val products = FakeProducts { _, page -> productPage(page, lastPage = 2) }

    @Test
    fun everyFilterChangeReloadsTheList() = runTest {
        val viewModel = viewModel()
        advanceUntilIdle()
        assertEquals(ProductFilter(sort = ProductSort.Recommended), products.requests.single().first)

        viewModel.sortBy(ProductSort.Cheap)
        advanceUntilIdle()
        viewModel.showOnlyDiscounted(true)
        advanceUntilIdle()
        viewModel.applyFilter(viewModel.state.value.filter.copy(material = "Дуб"))
        advanceUntilIdle()

        val expected = ProductFilter(material = "Дуб", onlyDiscounted = true, sort = ProductSort.Cheap)
        assertEquals(expected, products.requests.last().first)
        assertEquals(expected, viewModel.state.value.filter)
        assertEquals(4, products.requests.size)
    }

    @Test
    fun clearingKeepsTheSortOrderAndTheCity() = runTest {
        cityChoice.choose("khujand")
        val viewModel = viewModel()
        viewModel.applyFilter(ProductFilter(setOf("sofas"), minPrice = 100, sort = ProductSort.New))
        advanceUntilIdle()

        viewModel.clearFilter()
        advanceUntilIdle()

        assertEquals(0, viewModel.state.value.filter.activeCount)
        assertEquals(
            ProductFilter(cities = setOf("khujand"), sort = ProductSort.New),
            products.requests.last().first,
        )
    }

    @Test
    fun choicesAreLoadedWhenNeededAndOnlyOnce() = runTest {
        val viewModel = viewModel()
        advanceUntilIdle()
        assertEquals(emptyList(), catalog.calls)

        repeat(2) { viewModel.loadChoices() }
        advanceUntilIdle()
        viewModel.loadChoices()
        advanceUntilIdle()

        assertEquals(
            FilterChoices(UiState.Content(listOf(sofas, beds)), UiState.Content(options)),
            viewModel.state.value.choices,
        )
        assertEquals(listOf("categories", "filterOptions"), catalog.calls)
    }

    @Test
    fun retryLoadsOnlyTheChoicesThatFailed() = runTest {
        catalog.options = Outcome.Failure(AppError.Offline)
        val viewModel = viewModel()
        viewModel.loadChoices()
        advanceUntilIdle()
        assertEquals(UiState.Error(AppError.Offline), viewModel.state.value.choices.options)

        catalog.options = Outcome.Success(options)
        viewModel.loadChoices()
        advanceUntilIdle()

        assertEquals(UiState.Content(options), viewModel.state.value.choices.options)
        assertEquals(listOf("categories", "filterOptions", "filterOptions"), catalog.calls)
    }

    @Test
    fun onlyTheMissingCategoryLeavesTheFilter() = runTest {
        products.answer = { filter, page ->
            if ("sofas" in filter.categories) {
                Outcome.Failure(AppError.InvalidRequest)
            } else {
                productPage(page, lastPage = 2)
            }
        }
        catalog.freshCategories = Outcome.Success(listOf(beds))
        val viewModel = viewModel()
        viewModel.applyFilter(ProductFilter(setOf("sofas", "beds"), material = "Дуб"))
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(ProductFilter(setOf("beds"), material = "Дуб"), state.filter)
        assertEquals(40, (state.feed as UiState.Content).value.total)
        assertEquals(UiState.Content(listOf(beds)), state.choices.categories)
    }

    @Test
    fun rejectedFilterWithNothingMissingShowsTheErrorOnce() = runTest {
        products.answer = { _, _ -> Outcome.Failure(AppError.InvalidRequest) }
        catalog.freshCategories = Outcome.Success(listOf(sofas))
        val viewModel = viewModel()
        viewModel.applyFilter(ProductFilter(setOf("sofas")))
        advanceUntilIdle()

        assertEquals(UiState.Error(AppError.InvalidRequest), viewModel.state.value.feed)
        assertEquals(1, products.requests.size)
    }

    private fun viewModel() = CatalogViewModel(
        getTopCategories = GetTopCategoriesUseCase(catalog),
        catalog = catalog,
        products = products,
        dropMissingFilters = DropMissingFiltersUseCase(catalog, cityChoice),
        filter = filter,
        cityChoice = cityChoice,
    )
}
