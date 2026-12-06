package com.mebelshow.feature.product.domain

import com.mebelshow.core.domain.Branch
import com.mebelshow.core.domain.Contact
import com.mebelshow.core.domain.Product

data class ProductDetails(
    val product: Product,
    /** Для статистики салона; null — сервер его не прислал. */
    val storeId: Long?,
    val sku: String?,
    /** Безопасный HTML: сервер уже очистил его. Обычный текст он присылает без абзацев, одной строкой. */
    val descriptionHtml: String?,
    val imageUrls: List<String>,
    val videoUrls: List<String>,
    val specs: List<ProductSpec>,
    val contacts: List<Contact>,
    /** Филиалы, где товар можно посмотреть. */
    val showrooms: List<Branch>,
    val related: List<Product>,
)

/** Характеристика: «Материал» — «МДФ». */
data class ProductSpec(val name: String, val value: String)
