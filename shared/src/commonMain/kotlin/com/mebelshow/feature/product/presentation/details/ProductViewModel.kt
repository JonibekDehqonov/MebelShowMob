package com.mebelshow.feature.product.presentation.details

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mebelshow.core.domain.TrackedEvent
import com.mebelshow.core.domain.Tracker
import com.mebelshow.core.domain.contactTypeOf
import com.mebelshow.core.presentation.UiState
import com.mebelshow.core.presentation.toUiState
import com.mebelshow.feature.product.domain.ProductDetails
import com.mebelshow.feature.product.domain.ProductRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Страница одного товара. Цена должна быть сегодняшней, поэтому товар всегда берётся с сервера.
 * Открытие страницы и нажатия «Позвонить» и «Написать» уходят в статистику салона.
 */
class ProductViewModel(
    private val slug: String,
    private val products: ProductRepository,
    private val tracker: Tracker,
) : ViewModel() {
    private val _state = MutableStateFlow<UiState<ProductDetails>>(UiState.Loading)
    private var loading: Job? = null
    private var isViewCounted = false

    val state: StateFlow<UiState<ProductDetails>> = _state.asStateFlow()

    init {
        load()
    }

    fun retry() = load()

    /** Ссылку открыли; если это контакт салона, нажатие попадёт в его статистику. */
    fun linkOpened(url: String) {
        val details = (_state.value as? UiState.Content)?.value ?: return
        val storeId = details.storeId ?: return
        val type = (details.contacts + details.showrooms.flatMap { it.contacts }).contactTypeOf(url) ?: return

        tracker.track(TrackedEvent.ContactClicked(type, storeId, details.product.id))
    }

    private fun load() {
        if (loading?.isActive == true) {
            return
        }

        loading = viewModelScope.launch {
            _state.value = UiState.Loading
            _state.value = products.product(slug).toUiState()
            countView()
        }
    }

    /** Один раз на экран: «Повторить» после ошибки — это всё тот же просмотр. */
    private fun countView() {
        val details = (_state.value as? UiState.Content)?.value ?: return
        if (isViewCounted) {
            return
        }
        isViewCounted = true
        tracker.track(TrackedEvent.ProductViewed(details.product.id, details.product.slug, details.storeId))
    }
}
