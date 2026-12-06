package com.mebelshow.feature.product.domain

/** Какие товары показать. Пустой фильтр — все. Категории, города и салон задаются их slug. */
data class ProductFilter(
    val categories: Set<String> = emptySet(),
    val cities: Set<String> = emptySet(),
    val store: String? = null,
    /** Только эти товары, например из избранного. Сервер принимает до 100 slug. */
    val slugs: Set<String> = emptySet(),
    val minPrice: Int? = null,
    val maxPrice: Int? = null,
    val material: String? = null,
    val color: String? = null,
    val onlyDiscounted: Boolean = false,
    /** Часть названия или артикула. */
    val query: String = "",
    /** null — порядок выбирает сервер. */
    val sort: ProductSort? = null,
)

enum class ProductSort { Recommended, New, Cheap, Expensive, Discount }
