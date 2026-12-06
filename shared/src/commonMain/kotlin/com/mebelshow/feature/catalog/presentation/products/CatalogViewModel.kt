package com.mebelshow.feature.catalog.presentation.products

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mebelshow.core.domain.AppError
import com.mebelshow.core.domain.Outcome
import com.mebelshow.core.domain.Page
import com.mebelshow.core.presentation.PagedList
import com.mebelshow.core.presentation.Pager
import com.mebelshow.core.presentation.UiState
import com.mebelshow.core.presentation.toUiState
import com.mebelshow.feature.catalog.application.DropMissingFiltersUseCase
import com.mebelshow.feature.catalog.application.GetTopCategoriesUseCase
import com.mebelshow.feature.catalog.domain.CatalogRepository
import com.mebelshow.feature.catalog.domain.Category
import com.mebelshow.feature.catalog.domain.CityChoice
import com.mebelshow.feature.catalog.domain.FilterOptions
import com.mebelshow.feature.catalog.presentation.CatalogFilter
import com.mebelshow.feature.catalog.presentation.cleared
import com.mebelshow.core.domain.Product
import com.mebelshow.feature.product.domain.ProductFilter
import com.mebelshow.feature.product.domain.ProductRepository
import com.mebelshow.feature.product.domain.ProductSort
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CatalogUiState(
    /** Без города: он общий для всего приложения. */
    val filter: ProductFilter,
    val feed: UiState<PagedList<Product>> = UiState.Loading,
    val choices: FilterChoices = FilterChoices(),
)

/** Из чего выбирают в окне фильтра. Загружается, когда его открывают. */
data class FilterChoices(
    val categories: UiState<List<Category>> = UiState.Loading,
    val options: UiState<FilterOptions> = UiState.Loading,
)

class CatalogViewModel(
    private val getTopCategories: GetTopCategoriesUseCase,
    private val catalog: CatalogRepository,
    private val products: ProductRepository,
    private val dropMissingFilters: DropMissingFiltersUseCase,
    private val filter: CatalogFilter,
    cityChoice: CityChoice,
) : ViewModel() {
    private val choices = MutableStateFlow(FilterChoices())
    private val feed = Pager(viewModelScope, Product::id, ::loadPage)
    private var loadingChoices: Job? = null

    val state: StateFlow<CatalogUiState> = combine(filter.value, feed.state, choices, ::CatalogUiState)
        .stateIn(viewModelScope, SharingStarted.Eagerly, CatalogUiState(filter.value.value))

    init {
        viewModelScope.launch {
            combine(filter.value, cityChoice.slug) { filter, city ->
                filter.copy(cities = setOfNotNull(city))
            }.collect(feed::show)
        }
    }

    fun applyFilter(newFilter: ProductFilter) = filter.set(newFilter)

    fun sortBy(sort: ProductSort) = filter.set(filter.value.value.copy(sort = sort))

    fun showOnlyDiscounted(enabled: Boolean) = filter.set(filter.value.value.copy(onlyDiscounted = enabled))

    fun clearFilter() = filter.set(filter.value.value.cleared())

    fun loadMore() = feed.loadMore()

    fun retry() = feed.retry()

    fun refresh() = feed.refresh()

    /** Загружает только то, чего ещё нет: подходит и для открытия окна, и для «Повторить». */
    fun loadChoices() {
        if (loadingChoices?.isActive == true) {
            return
        }

        loadingChoices = viewModelScope.launch {
            launch {
                if (choices.value.categories !is UiState.Content) {
                    updateChoices { it.copy(categories = UiState.Loading) }
                    val loaded = getTopCategories().toUiState()
                    updateChoices { it.copy(categories = loaded) }
                }
            }
            launch {
                if (choices.value.options !is UiState.Content) {
                    updateChoices { it.copy(options = UiState.Loading) }
                    val loaded = catalog.filterOptions().toUiState()
                    updateChoices { it.copy(options = loaded) }
                }
            }
        }
    }

    private fun updateChoices(change: (FilterChoices) -> FilterChoices) {
        choices.value = change(choices.value)
    }

    private suspend fun loadPage(query: ProductFilter, page: Int): Outcome<Page<Product>> {
        val result = products.products(query, page)

        if (result == Outcome.Failure(AppError.InvalidRequest)) {
            val existing = dropMissingFilters(query)
            // Справочник обновился: показываем его и в окне фильтра.
            val categories = getTopCategories().toUiState()
            updateChoices { it.copy(categories = categories) }
            // Если что-то исчезло, фильтр изменится и список загрузится сам.
            filter.set(filter.value.value.copy(categories = existing))
        }

        return result
    }
}
