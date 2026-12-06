package com.mebelshow.feature.search.presentation

import com.mebelshow.core.domain.AppError
import com.mebelshow.core.domain.Outcome
import com.mebelshow.core.presentation.PickedPhoto
import com.mebelshow.feature.product.domain.ProductFilter
import com.mebelshow.feature.search.domain.PhotoMatch
import com.mebelshow.testing.FakeCatalog
import com.mebelshow.testing.FakeCityChoice
import com.mebelshow.testing.FakePhotoSearch
import com.mebelshow.testing.FakeProducts
import com.mebelshow.testing.FakeSearchHistory
import com.mebelshow.testing.MainDispatcherTest
import com.mebelshow.testing.category
import com.mebelshow.testing.productPage
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest : MainDispatcherTest() {
    private val products = FakeProducts(answer = { _, page -> productPage(page, lastPage = 1) })
    private val history = FakeSearchHistory()
    private val photoSearch = FakePhotoSearch()
    private val cityChoice = FakeCityChoice("dushanbe")
    private val catalog = FakeCatalog()

    private fun TestScope.viewModel(initialQuery: String = "") =
        SearchViewModel(initialQuery, products, history, photoSearch, cityChoice, catalog).also { runCurrent() }

    @Test
    fun searchWaitsForThePauseAfterTyping() = runTest {
        val viewModel = viewModel()

        viewModel.type("ди")
        advanceTimeBy(TYPING_PAUSE_MILLIS - 1)
        viewModel.type("диван ")
        advanceTimeBy(TYPING_PAUSE_MILLIS - 1)
        assertEquals(emptyList(), products.requests)

        advanceTimeBy(2)

        assertEquals(listOf(ProductFilter(cities = setOf("dushanbe"), query = "диван") to 1), products.requests)
        assertNotNull(viewModel.state.value.results)
    }

    @Test
    fun shortQueryShowsSuggestionsWithoutAsking() = runTest {
        val viewModel = viewModel()
        viewModel.type("диван")
        advanceUntilIdle()

        viewModel.type("д")
        runCurrent()

        assertNull(viewModel.state.value.results)
        assertEquals(1, products.requests.size)
    }

    @Test
    fun queryFromALinkIsSearchedAtOnce() = runTest {
        viewModel(initialQuery = "шкаф")
        advanceUntilIdle()

        assertEquals(listOf(ProductFilter(cities = setOf("dushanbe"), query = "шкаф") to 1), products.requests)
    }

    @Test
    fun submitSearchesWithoutThePauseAndRemembersTheQuery() = runTest {
        val viewModel = viewModel()
        viewModel.type("диван")

        viewModel.submit()
        runCurrent()

        assertEquals(1, products.requests.size)
        assertEquals(listOf("диван"), history.queries.value)

        advanceUntilIdle()
        assertEquals(1, products.requests.size, "после паузы тот же запрос не повторяется")
    }

    @Test
    fun otherCityRepeatsTheSearch() = runTest {
        val viewModel = viewModel()
        viewModel.type("диван")
        advanceUntilIdle()

        cityChoice.choose(null)
        advanceUntilIdle()

        assertEquals(ProductFilter(query = "диван"), products.requests.last().first)
    }

    @Test
    fun onlyTopLevelCategoriesAreSuggested() = runTest {
        catalog.categories = Outcome.Success(
            listOf(category("divany"), category("uglovye", parentId = 1)) + (1..10).map { category("c$it") },
        )

        val viewModel = viewModel()
        advanceUntilIdle()

        assertEquals(listOf("divany") + (1..7).map { "c$it" }, viewModel.state.value.categories.map { it.slug })
    }

    @Test
    fun photoSearchFindsTheMatch() = runTest {
        val match = PhotoMatch(setOf("divany"), color = "seryj")
        photoSearch.answer = { Outcome.Success(match) }
        val viewModel = viewModel()
        val photo = byteArrayOf(1, 2, 3)

        viewModel.searchByPhoto(PickedPhoto.Jpeg(photo))
        runCurrent()

        assertEquals(PhotoState.Found(match), viewModel.state.value.photo)
        assertEquals(listOf(photo), photoSearch.photos)

        viewModel.photoHandled()
        runCurrent()
        assertEquals(PhotoState.Idle, viewModel.state.value.photo)
    }

    @Test
    fun photoSearchExplainsWhyNothingWasFound() = runTest {
        val viewModel = viewModel()

        photoSearch.answer = { Outcome.Success(null) }
        viewModel.searchByPhoto(PickedPhoto.Jpeg(byteArrayOf(1)))
        runCurrent()
        assertEquals(PhotoState.NotFound, viewModel.state.value.photo)

        photoSearch.answer = { Outcome.Failure(AppError.Busy) }
        viewModel.searchByPhoto(PickedPhoto.Jpeg(byteArrayOf(1)))
        runCurrent()
        assertEquals(PhotoState.Failed(AppError.Busy), viewModel.state.value.photo)

        viewModel.searchByPhoto(PickedPhoto.Unreadable)
        runCurrent()
        assertEquals(PhotoState.Unreadable, viewModel.state.value.photo)
        assertEquals(2, photoSearch.photos.size, "испорченный файл на сервер не уходит")
    }

    @Test
    fun closedPickerChangesNothing() = runTest {
        val viewModel = viewModel()

        viewModel.searchByPhoto(null)
        runCurrent()

        assertEquals(PhotoState.Idle, viewModel.state.value.photo)
        assertEquals(emptyList(), photoSearch.photos)
    }
}
