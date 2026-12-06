package com.mebelshow.feature.store.domain

import com.mebelshow.core.domain.Branch
import com.mebelshow.core.domain.Contact

/** Товаров салона здесь нет: это обычный список товаров с фильтром по салону. */
data class StoreDetails(
    val store: Store,
    val description: String?,
    val branches: List<Branch>,
    val contacts: List<Contact>,
)
