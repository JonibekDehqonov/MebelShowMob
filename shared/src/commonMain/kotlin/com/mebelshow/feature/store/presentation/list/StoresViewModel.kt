package com.mebelshow.feature.store.presentation.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mebelshow.core.presentation.PagedList
import com.mebelshow.core.presentation.Pager
import com.mebelshow.core.presentation.UiState
import com.mebelshow.feature.catalog.domain.CityChoice
import com.mebelshow.feature.store.domain.Store
import com.mebelshow.feature.store.domain.StoreRepository
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** Салоны выбранного города; без города — все. */
class StoresViewModel(stores: StoreRepository, cityChoice: CityChoice) : ViewModel() {
    private val feed = Pager<CityQuery, Store>(viewModelScope, Store::id) { query, page ->
        stores.stores(setOfNotNull(query.slug), page)
    }

    val state: StateFlow<UiState<PagedList<Store>>> = feed.state

    init {
        viewModelScope.launch {
            cityChoice.slug.collect { feed.show(CityQuery(it)) }
        }
    }

    fun loadMore() = feed.loadMore()

    fun retry() = feed.retry()

    fun refresh() = feed.refresh()
}

/** Pager не принимает null, а «все города» — это и есть null. */
internal data class CityQuery(val slug: String?)
