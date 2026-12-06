package com.mebelshow.feature.catalog.presentation

import com.mebelshow.feature.product.domain.ProductFilter
import com.mebelshow.feature.product.domain.ProductSort
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Фильтр каталога, один на приложение: другой экран может задать его и открыть
 * каталог. Города здесь нет, он хранится отдельно и действует везде.
 */
class CatalogFilter {
    private val _value = MutableStateFlow(ProductFilter(sort = ProductSort.Recommended))
    val value: StateFlow<ProductFilter> = _value.asStateFlow()

    fun set(filter: ProductFilter) {
        _value.value = filter
    }

    /**
     * Каталог, открытый с другого экрана: по ссылке помощника, разделу из подсказок
     * поиска или по фото. Скидки показываем самыми большими вперёд, как на сайте.
     */
    fun show(categories: Set<String> = emptySet(), color: String? = null, onlyDiscounted: Boolean = false) {
        val sort = if (onlyDiscounted) ProductSort.Discount else ProductSort.Recommended
        set(ProductFilter(categories = categories, color = color, onlyDiscounted = onlyDiscounted, sort = sort))
    }
}

/** Сколько условий задано. Порядок товаров условием не считается. */
internal val ProductFilter.activeCount: Int
    get() = categories.size +
        listOf(minPrice != null || maxPrice != null, material != null, color != null, onlyDiscounted).count { it }

/** Убирает условия, но не порядок товаров. */
internal fun ProductFilter.cleared() = ProductFilter(sort = sort)
