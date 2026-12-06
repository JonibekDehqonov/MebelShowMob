package com.mebelshow.feature.catalog.domain

import com.mebelshow.core.domain.Outcome

/**
 * Справочники каталога. Категории и города хранятся на телефоне: они открываются
 * сразу и доступны без интернета. С [refresh] в них придут последние изменения с сервера.
 */
interface CatalogRepository {
    suspend fun categories(refresh: Boolean = false): Outcome<List<Category>>

    suspend fun cities(refresh: Boolean = false): Outcome<List<City>>

    suspend fun filterOptions(): Outcome<FilterOptions>
}
