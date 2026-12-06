package com.mebelshow.feature.store.presentation.details

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mebelshow.core.domain.Product
import com.mebelshow.core.domain.TrackedEvent
import com.mebelshow.core.domain.Tracker
import com.mebelshow.core.domain.contactTypeOf
import com.mebelshow.core.presentation.PagedList
import com.mebelshow.core.presentation.Pager
import com.mebelshow.core.presentation.UiState
import com.mebelshow.core.presentation.toUiState
import com.mebelshow.feature.product.domain.ProductFilter
import com.mebelshow.feature.product.domain.ProductRepository
import com.mebelshow.feature.store.domain.StoreDetails
import com.mebelshow.feature.store.domain.StoreRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class StoreUiState(
    val details: UiState<StoreDetails> = UiState.Loading,
    val products: UiState<PagedList<Product>> = UiState.Loading,
)

/**
 * Страница салона: сам салон и его товары, которые подгружаются страницами.
 * Открытие страницы и нажатия на контакты уходят в статистику салона.
 */
class StoreViewModel(
    private val slug: String,
    private val stores: StoreRepository,
    products: ProductRepository,
    private val tracker: Tracker,
) : ViewModel() {
    private var isViewCounted = false
    private val details = MutableStateFlow<UiState<StoreDetails>>(UiState.Loading)
    private val feed = Pager<ProductFilter, Product>(viewModelScope, Product::id) { filter, page ->
        products.products(filter, page)
    }
    private var loading: Job? = null

    val state: StateFlow<StoreUiState> = combine(details, feed.state, ::StoreUiState)
        .stateIn(viewModelScope, SharingStarted.Eagerly, StoreUiState())

    init {
        loadDetails(showLoading = true)
        feed.show(ProductFilter(store = slug))
    }

    fun loadMore() = feed.loadMore()

    fun retry() {
        if (details.value is UiState.Error) {
            loadDetails(showLoading = true)
        }
        feed.retry()
    }

    /** Ссылку открыли; если это контакт салона или звонок в филиал, нажатие попадёт в статистику. */
    fun linkOpened(url: String) {
        val loaded = (details.value as? UiState.Content)?.value ?: return
        val type = (loaded.contacts + loaded.branches.flatMap { it.contacts }).contactTypeOf(url) ?: return

        tracker.track(TrackedEvent.ContactClicked(type, loaded.store.id))
    }

    /** Прежняя страница остаётся на экране, пока не придёт новая. */
    fun refresh() {
        loadDetails(showLoading = false)
        feed.refresh()
    }

    private fun loadDetails(showLoading: Boolean) {
        if (loading?.isActive == true) {
            return
        }

        loading = viewModelScope.launch {
            if (showLoading) {
                details.value = UiState.Loading
            }
            val result = stores.store(slug).toUiState()

            // Не получилось обновить — оставляем то, что уже показано.
            if (result is UiState.Content || details.value !is UiState.Content) {
                details.value = result
            }
            countView()
        }
    }

    /** Один раз на экран: обновление и «Повторить» — это всё тот же просмотр. */
    private fun countView() {
        val loaded = (details.value as? UiState.Content)?.value ?: return
        if (isViewCounted) {
            return
        }
        isViewCounted = true
        tracker.track(TrackedEvent.StoreViewed(loaded.store.id, loaded.store.slug))
    }
}
