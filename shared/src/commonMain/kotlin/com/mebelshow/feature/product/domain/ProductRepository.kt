package com.mebelshow.feature.product.domain

import com.mebelshow.core.domain.Outcome
import com.mebelshow.core.domain.Page
import com.mebelshow.core.domain.Product

interface ProductRepository {
    /** @param perPage null — сколько решит сервер; больше 50 он не отдаёт. */
    suspend fun products(filter: ProductFilter = ProductFilter(), page: Int = 1, perPage: Int? = null): Outcome<Page<Product>>

    suspend fun product(slug: String): Outcome<ProductDetails>
}
