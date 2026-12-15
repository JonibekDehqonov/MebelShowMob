package com.mebelshow.feature.catalog.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mebelshow.core.domain.AppError
import com.mebelshow.core.domain.Outcome
import com.mebelshow.core.domain.Page
import com.mebelshow.core.presentation.PagedList
import com.mebelshow.core.presentation.Pager
import com.mebelshow.core.presentation.UiState
import com.mebelshow.feature.catalog.application.DropMissingFiltersUseCase
import com.mebelshow.feature.catalog.application.GetTopCategoriesUseCase
import com.mebelshow.feature.catalog.domain.Category
import com.mebelshow.feature.catalog.domain.CityChoice
import com.mebelshow.feature.catalog.presentation.CatalogFilter
import com.mebelshow.core.domain.Product
import com.mebelshow.feature.product.domain.ProductFilter
import com.mebelshow.feature.product.domain.ProductRepository
import com.mebelshow.feature.product.domain.ProductSort
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val categories: List<Category> = emptyList(),
    /** slug выбранной категории. null — все товары. */
    val selectedCategory: String? = null,
    /** Пусто — скидок нет или они не загрузились: раздел не показываем. */
    val discounts: List<Product> = emptyList(),
    val feed: UiState<PagedList<Product>> = UiState.Loading,
)

class HomeViewModel(
    private val getTopCategories: GetTopCategoriesUseCase,
    private val products: ProductRepository,
    private val dropMissingFilters: DropMissingFiltersUseCase,
    private val cityChoice: CityChoice,
    private val catalogFilter: CatalogFilter,
) : ViewModel() {
    private val categories = MutableStateFlow<List<Category>>(emptyList())
    private val selectedCategory = MutableStateFlow<String?>(null)
    private val discounts = MutableStateFlow<List<Product>>(emptyList())
    private val feed = Pager(viewModelScope, Product::id, ::loadPage)

    private var loadingCategories: Job? = null
    private var loadingDiscounts: Job? = null

    val state: StateFlow<HomeUiState> =
        combine(categories, selectedCategory, discounts, feed.state, ::HomeUiState)
            .stateIn(viewModelScope, SharingStarted.Eagerly, HomeUiState())

    init {
        loadCategories(refresh = false)

        viewModelScope.launch {
            cityChoice.slug.collect { city ->
                // Скидки прежнего города убираем сразу, не дожидаясь ответа.
                discounts.value = emptyList()
                loadDiscounts(city)
            }
        }
        viewModelScope.launch {
            combine(selectedCategory, cityChoice.slug) { category, city ->
                ProductFilter(
                    categories = setOfNotNull(category),
                    cities = setOfNotNull(city),
                    sort = ProductSort.Recommended,
                )
            }.collect(feed::show)
        }
    }

    fun selectCategory(slug: String?) {
        selectedCategory.value = slug
    }

    fun loadMore() = feed.loadMore()

    fun retry() {
        feed.retry()
        loadWhatIsMissing()
    }

    fun refresh() {
        feed.refresh()
        loadCategories(refresh = true)
        viewModelScope.launch { loadDiscounts(cityChoice.slug.first()) }
    }

    /** Каталог откроется сразу со скидками. */
    fun showDiscountsInCatalog() {
        catalogFilter.set(ProductFilter(onlyDiscounted = true, sort = ProductSort.Discount))
    }

    private fun loadWhatIsMissing() {
        if (categories.value.isEmpty()) {
            loadCategories(refresh = false)
        }
        if (discounts.value.isEmpty()) {
            viewModelScope.launch { loadDiscounts(cityChoice.slug.first()) }
        }
    }

    /** Ошибку не показываем: товары видны и без этого ряда. */
    private fun loadCategories(refresh: Boolean) {
        loadingCategories?.cancel()
        loadingCategories = viewModelScope.launch {
            val result = getTopCategories(refresh)

            if (result is Outcome.Success) {
                categories.value = result.value

                // Товары в выбранной кончились: её чипа больше нет, снять выбор было бы нечем.
                if (result.value.none { it.slug == selectedCategory.value }) {
                    selectedCategory.value = null
                }
            }
        }
    }

    private fun loadDiscounts(city: String?) {
        loadingDiscounts?.cancel()
        loadingDiscounts = viewModelScope.launch {
            val filter = ProductFilter(
                cities = setOfNotNull(city),
                onlyDiscounted = true,
                sort = ProductSort.Discount,
            )
            val result = products.products(filter)

            if (result is Outcome.Success) {
                discounts.value = result.value.items
            }
        }
    }

    private suspend fun loadPage(filter: ProductFilter, page: Int): Outcome<Page<Product>> {
        val result = products.products(filter, page)

        if (result == Outcome.Failure(AppError.InvalidRequest)) {
            // Если что-то исчезло, фильтр изменится и лента загрузится сама.
            selectedCategory.value = dropMissingFilters(filter).firstOrNull()
        }

        return result
    }
}
