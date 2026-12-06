package com.mebelshow.feature.store.domain

/** Салон в списке. Для страницы салона есть [StoreDetails]. */
data class Store(
    val id: Long,
    val slug: String,
    val name: String,
    val logoUrl: String?,
    val coverUrl: String?,
    val city: String?,
    /** null — сервер не посчитал. Это не то же самое, что ноль. */
    val branchCount: Int?,
    val productsCount: Int?,
    /** Страница на сайте — для кнопки «Поделиться». */
    val shareUrl: String,
)
