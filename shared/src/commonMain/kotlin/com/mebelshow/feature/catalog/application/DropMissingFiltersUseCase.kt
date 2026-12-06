package com.mebelshow.feature.catalog.application

import com.mebelshow.core.domain.Outcome
import com.mebelshow.feature.catalog.domain.CatalogRepository
import com.mebelshow.feature.catalog.domain.CityChoice
import com.mebelshow.feature.product.domain.ProductFilter

/**
 * Сервер не принял фильтр. Скорее всего, категорию или город удалили, а на
 * телефоне остался старый справочник. Обновляет его, сбрасывает исчезнувший
 * город и возвращает те категории фильтра, которые ещё есть.
 */
class DropMissingFiltersUseCase(
    private val catalog: CatalogRepository,
    private val cityChoice: CityChoice,
) {
    suspend operator fun invoke(filter: ProductFilter): Set<String> {
        val categories = catalog.categories(refresh = true)
        val cities = catalog.cities(refresh = true)

        if (cities is Outcome.Success && !cities.value.map { it.slug }.containsAll(filter.cities)) {
            cityChoice.choose(null)
        }

        return when (categories) {
            is Outcome.Success -> filter.categories intersect categories.value.map { it.slug }.toSet()
            is Outcome.Failure -> filter.categories
        }
    }
}
