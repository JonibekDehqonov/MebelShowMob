package com.mebelshow.feature.catalog.presentation.city

import com.mebelshow.core.domain.AppError
import com.mebelshow.core.domain.Outcome
import com.mebelshow.core.presentation.UiState
import com.mebelshow.testing.FakeCatalog
import com.mebelshow.testing.FakeCityChoice
import com.mebelshow.testing.MainDispatcherTest
import com.mebelshow.testing.city
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class CityViewModelTest : MainDispatcherTest() {
    private val khujand = city("khujand", name = "Худжанд")

    @Test
    fun chosenCityIsShownByName() = runTest {
        val choice = FakeCityChoice()
        val viewModel = CityViewModel(FakeCatalog(cities = Outcome.Success(listOf(khujand))), choice)
        advanceUntilIdle()
        assertNull(viewModel.state.value.selectedName)

        viewModel.choose("khujand")
        advanceUntilIdle()
        assertEquals("Худжанд", viewModel.state.value.selectedName)
        assertEquals("khujand", choice.slug.value)

        viewModel.choose(null)
        advanceUntilIdle()
        assertNull(viewModel.state.value.selectedName)
    }

    @Test
    fun citiesAreLoadedAgainOnlyAfterAnError() = runTest {
        val catalog = FakeCatalog()
        val viewModel = CityViewModel(catalog, FakeCityChoice())
        advanceUntilIdle()
        assertEquals(UiState.Error(AppError.Offline), viewModel.state.value.cities)

        catalog.cities = Outcome.Success(listOf(khujand))
        repeat(2) { viewModel.load() }
        advanceUntilIdle()
        viewModel.load()
        advanceUntilIdle()

        assertEquals(UiState.Content(listOf(khujand)), viewModel.state.value.cities)
        assertEquals(2, catalog.calls.size)
    }

    @Test
    fun cityThatRanOutOfProductsIsReset() = runTest {
        val choice = FakeCityChoice("khorog")
        val viewModel = CityViewModel(FakeCatalog(cities = Outcome.Success(listOf(khujand))), choice)
        advanceUntilIdle()

        assertNull(choice.slug.value)
        assertEquals(UiState.Content(listOf(khujand)), viewModel.state.value.cities)
    }

    @Test
    fun cityMissingOnlyFromTheSavedListIsKept() = runTest {
        val choice = FakeCityChoice("khorog")
        val catalog = FakeCatalog(cities = Outcome.Success(listOf(khujand)))
        catalog.freshCities = Outcome.Success(listOf(khujand, city("khorog", name = "Хорог")))
        val viewModel = CityViewModel(catalog, choice)
        advanceUntilIdle()

        assertEquals("khorog", choice.slug.value)
        assertEquals("Хорог", viewModel.state.value.selectedName)
    }
}
