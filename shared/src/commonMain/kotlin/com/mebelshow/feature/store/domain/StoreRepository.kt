package com.mebelshow.feature.store.domain

import com.mebelshow.core.domain.Outcome
import com.mebelshow.core.domain.Page

interface StoreRepository {
    /** @param cities slug городов; пустой набор — салоны всех городов. */
    suspend fun stores(cities: Set<String> = emptySet(), page: Int = 1): Outcome<Page<Store>>

    suspend fun store(slug: String): Outcome<StoreDetails>
}
