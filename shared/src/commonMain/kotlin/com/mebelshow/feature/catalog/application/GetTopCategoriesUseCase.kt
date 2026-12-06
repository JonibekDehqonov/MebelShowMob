package com.mebelshow.feature.catalog.application

import com.mebelshow.core.domain.Outcome
import com.mebelshow.core.domain.map
import com.mebelshow.feature.catalog.domain.CatalogRepository
import com.mebelshow.feature.catalog.domain.Category

/** Только верхний уровень, как на сайте. Порядок задаёт сервер. */
class GetTopCategoriesUseCase(private val catalog: CatalogRepository) {
    suspend operator fun invoke(refresh: Boolean = false): Outcome<List<Category>> =
        catalog.categories(refresh).map { categories -> categories.filter(Category::isTopLevel) }
}
