package com.mebelshow.feature.store.presentation.details

import com.mebelshow.core.domain.AppError
import com.mebelshow.core.domain.Outcome
import com.mebelshow.core.presentation.UiState
import com.mebelshow.feature.product.domain.ProductFilter
import com.mebelshow.feature.store.domain.StoreDetails
import com.mebelshow.core.domain.ContactType
import com.mebelshow.core.domain.TrackedEvent
import com.mebelshow.testing.FakeProducts
import com.mebelshow.testing.FakeTracker
import com.mebelshow.testing.branch
import com.mebelshow.testing.contact
import com.mebelshow.testing.FakeStores
import com.mebelshow.testing.MainDispatcherTest
import com.mebelshow.testing.productPage
import com.mebelshow.testing.storeDetails
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class StoreViewModelTest : MainDispatcherTest() {
    private val details = storeDetails()
    private var answer: Outcome<StoreDetails> = Outcome.Success(details)
    private val stores = FakeStores(details = { answer })
    private val products = FakeProducts { _, page -> productPage(page, lastPage = 1) }
    private val tracker = FakeTracker()

    @Test
    fun storeAndOnlyItsProductsAreLoaded() = runTest {
        val viewModel = StoreViewModel("armon", stores, products, tracker)
        advanceUntilIdle()

        assertEquals(UiState.Content(details), viewModel.state.value.details)
        assertEquals(listOf("armon"), stores.detailRequests)
        assertEquals(listOf(ProductFilter(store = "armon") to 1), products.requests)
    }

    @Test
    fun failedRefreshKeepsTheShownStore() = runTest {
        val viewModel = StoreViewModel("armon", stores, products, tracker)
        advanceUntilIdle()

        answer = Outcome.Failure(AppError.Offline)
        viewModel.refresh()
        advanceUntilIdle()

        assertEquals(UiState.Content(details), viewModel.state.value.details)
        assertEquals(2, stores.detailRequests.size)
    }

    @Test
    fun retryLoadsTheStoreAgainAfterAnError() = runTest {
        answer = Outcome.Failure(AppError.Offline)
        val viewModel = StoreViewModel("armon", stores, products, tracker)
        advanceUntilIdle()
        assertEquals(UiState.Error(AppError.Offline), viewModel.state.value.details)

        answer = Outcome.Success(details)
        viewModel.retry()
        advanceUntilIdle()

        assertEquals(UiState.Content(details), viewModel.state.value.details)
    }

    @Test
    fun refreshDoesNotCountASecondView() = runTest {
        val viewModel = StoreViewModel("armon", stores, products, tracker)
        advanceUntilIdle()

        viewModel.refresh()
        advanceUntilIdle()

        assertEquals(listOf<TrackedEvent>(TrackedEvent.StoreViewed(details.store.id, details.store.slug)), tracker.events)
    }

    @Test
    fun contactsOfTheStoreAndItsBranchesAreCountedAsClicks() = runTest {
        answer = Outcome.Success(
            storeDetails(branches = listOf(branch(1, contacts = listOf(contact(9, ContactType.Instagram, "https://instagram.com/armon.khujand"))))),
        )
        val viewModel = StoreViewModel("armon", stores, products, tracker)
        advanceUntilIdle()
        tracker.events.clear()

        viewModel.linkOpened("https://t.me/armon")
        viewModel.linkOpened("https://instagram.com/armon.khujand")
        viewModel.linkOpened("https://maps.example.test/1")

        assertEquals(
            listOf<TrackedEvent>(
                TrackedEvent.ContactClicked(ContactType.Telegram, details.store.id),
                TrackedEvent.ContactClicked(ContactType.Instagram, details.store.id),
            ),
            tracker.events,
        )
    }
}
