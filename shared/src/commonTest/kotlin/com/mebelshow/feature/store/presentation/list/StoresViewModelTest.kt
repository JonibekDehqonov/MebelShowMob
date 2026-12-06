package com.mebelshow.feature.store.presentation.list

import com.mebelshow.testing.FakeCityChoice
import com.mebelshow.testing.FakeStores
import com.mebelshow.testing.MainDispatcherTest
import com.mebelshow.testing.storePage
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class StoresViewModelTest : MainDispatcherTest() {
    @Test
    fun storesFollowTheChosenCity() = runTest {
        val cityChoice = FakeCityChoice()
        val stores = FakeStores(answer = { _, page -> storePage(page, lastPage = 2) })
        val viewModel = StoresViewModel(stores, cityChoice)
        advanceUntilIdle()

        viewModel.loadMore()
        advanceUntilIdle()
        cityChoice.choose("khujand")
        advanceUntilIdle()

        assertEquals(listOf(emptySet<String>() to 1, emptySet<String>() to 2, setOf("khujand") to 1), stores.requests)
    }
}
