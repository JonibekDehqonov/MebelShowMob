package com.mebelshow.feature.catalog.presentation.city

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mebelshow.core.presentation.UiState
import com.mebelshow.core.presentation.toUiState
import com.mebelshow.feature.catalog.domain.CatalogRepository
import com.mebelshow.feature.catalog.domain.City
import com.mebelshow.feature.catalog.domain.CityChoice
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CityUiState(
    val cities: UiState<List<City>> = UiState.Loading,
    val selectedSlug: String? = null,
) {
    /** null — выбраны все города или список ещё не загрузился. */
    val selectedName: String?
        get() = (cities as? UiState.Content)?.value?.find { it.slug == selectedSlug }?.name
}

class CityViewModel(
    private val catalog: CatalogRepository,
    private val choice: CityChoice,
) : ViewModel() {
    private val cities = MutableStateFlow<UiState<List<City>>>(UiState.Loading)
    private var loading: Job? = null

    val state: StateFlow<CityUiState> = combine(cities, choice.slug, ::CityUiState)
        .stateIn(viewModelScope, SharingStarted.Eagerly, CityUiState())

    init {
        load()
    }

    /** Уже загруженный список второй раз не запрашивается. */
    fun load() {
        if (loading?.isActive == true || cities.value is UiState.Content) {
            return
        }

        loading = viewModelScope.launch {
            cities.value = UiState.Loading
            cities.value = catalog.cities().toUiState()
        }
    }

    fun choose(slug: String?) {
        viewModelScope.launch { choice.choose(slug) }
    }
}
