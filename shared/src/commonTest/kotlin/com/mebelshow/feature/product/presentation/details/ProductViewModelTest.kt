package com.mebelshow.feature.product.presentation.details

import com.mebelshow.core.domain.AppError
import com.mebelshow.core.domain.Outcome
import com.mebelshow.core.presentation.UiState
import com.mebelshow.feature.product.domain.ProductDetails
import com.mebelshow.core.domain.ContactType
import com.mebelshow.core.domain.TrackedEvent
import com.mebelshow.testing.FakeProducts
import com.mebelshow.testing.FakeTracker
import com.mebelshow.testing.branch
import com.mebelshow.testing.contact
import com.mebelshow.testing.MainDispatcherTest
import com.mebelshow.testing.productDetails
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class ProductViewModelTest : MainDispatcherTest() {
    private val details = productDetails()
    private val tracker = FakeTracker()

    @Test
    fun productIsLoadedBySlug() = runTest {
        val products = FakeProducts(details = { Outcome.Success(details) }) { _, _ -> error("Списки не нужны") }
        val viewModel = ProductViewModel("divan-milan", products, tracker)
        assertEquals(UiState.Loading, viewModel.state.value)

        advanceUntilIdle()

        assertEquals(UiState.Content(details), viewModel.state.value)
        assertEquals(listOf("divan-milan"), products.detailRequests)
    }

    @Test
    fun retryAfterAnErrorAsksOnce() = runTest {
        var answer: Outcome<ProductDetails> = Outcome.Failure(AppError.Offline)
        val products = FakeProducts(details = { answer }) { _, _ -> error("Списки не нужны") }
        val viewModel = ProductViewModel("divan-milan", products, tracker)
        advanceUntilIdle()
        assertEquals(UiState.Error(AppError.Offline), viewModel.state.value)

        answer = Outcome.Success(details)
        // Нетерпеливые нажатия «Повторить» не должны слать запрос за запросом.
        repeat(3) { viewModel.retry() }
        advanceUntilIdle()

        assertEquals(UiState.Content(details), viewModel.state.value)
        assertEquals(2, products.detailRequests.size)
    }

    @Test
    fun viewIsCountedOnceAndOnlyWhenTheProductIsShown() = runTest {
        var answer: Outcome<ProductDetails> = Outcome.Failure(AppError.Offline)
        val products = FakeProducts(details = { answer }) { _, _ -> error("Списки не нужны") }
        val viewModel = ProductViewModel("divan-milan", products, tracker)
        advanceUntilIdle()
        assertEquals(emptyList(), tracker.events)

        answer = Outcome.Success(details)
        viewModel.retry()
        advanceUntilIdle()
        viewModel.retry()
        advanceUntilIdle()

        assertEquals(listOf<TrackedEvent>(TrackedEvent.ProductViewed(details.product.id, details.product.slug, 19)), tracker.events)
    }

    @Test
    fun onlyContactsOfTheStoreAreCountedAsClicks() = runTest {
        val shown = productDetails(
            showrooms = listOf(branch(1, contacts = listOf(contact(9, ContactType.WhatsApp, "https://wa.me/992900000009")))),
        )
        val products = FakeProducts(details = { Outcome.Success(shown) }) { _, _ -> error("Списки не нужны") }
        val viewModel = ProductViewModel("divan-milan", products, tracker)
        advanceUntilIdle()
        tracker.events.clear()

        viewModel.linkOpened("https://t.me/armon")
        viewModel.linkOpened("https://wa.me/992900000009")
        // Номер, которого нет в списке, — всё равно звонок.
        viewModel.linkOpened("tel:+992900000777")
        viewModel.linkOpened("https://maps.example.test/1")
        viewModel.linkOpened("https://example.test/video.mp4")

        val productId = shown.product.id
        assertEquals(
            listOf<TrackedEvent>(
                TrackedEvent.ContactClicked(ContactType.Telegram, 19, productId),
                TrackedEvent.ContactClicked(ContactType.WhatsApp, 19, productId),
                TrackedEvent.ContactClicked(ContactType.Phone, 19, productId),
            ),
            tracker.events,
        )
    }

    @Test
    fun clickIsNotCountedWithoutAKnownStore() = runTest {
        val products = FakeProducts(details = { Outcome.Success(details.copy(storeId = null)) }) { _, _ -> error("Списки не нужны") }
        val viewModel = ProductViewModel("divan-milan", products, tracker)
        advanceUntilIdle()

        viewModel.linkOpened("https://t.me/armon")

        assertEquals(listOf<TrackedEvent>(TrackedEvent.ProductViewed(details.product.id, details.product.slug, null)), tracker.events)
    }
}
