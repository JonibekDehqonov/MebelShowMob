package com.mebelshow.core.domain

/** Товар в списке. Нужен каталогу, салонам и избранному, поэтому лежит в core. */
data class Product(
    val id: Long,
    val slug: String,
    val name: String,
    val price: Price,
    val imageUrl: String?,
    val store: ProductStore?,
    val city: String?,
    /** В скольких филиалах товар можно посмотреть. */
    val showroomCount: Int,
    /** Страница на сайте — для кнопки «Поделиться». */
    val shareUrl: String,
)

/**
 * Цену сервер присылает готовым текстом в валюте салона («2 400 с.»), а ещё
 * «Договорная» или «Бесплатно». Списка валют в приложении нет.
 */
data class Price(val text: String, val discount: Discount? = null)

data class Discount(val percent: Int, val oldPriceText: String)

/** Салон, который продаёт товар. */
data class ProductStore(val slug: String, val name: String, val logoUrl: String?)
