package com.mebelshow.feature.favorites.domain

import kotlinx.coroutines.flow.Flow

/**
 * Избранные товары. Хранятся на телефоне без входа в аккаунт, как на сайте:
 * хранится только slug, а цену и фото каждый раз даёт сервер.
 */
interface FavoriteProducts {
    /** slug товаров, сначала добавленные последними. */
    val slugs: Flow<List<String>>

    suspend fun setFavorite(slug: String, isFavorite: Boolean)
}

/** Больше товаров по списку slug сервер за раз не отдаёт. */
const val MAX_FAVORITES = 100

/**
 * Список после нажатия на сердечко. Новый товар встаёт первым, а если места
 * уже нет, из списка уходит самый давний: молча отказать было бы хуже.
 */
fun List<String>.withFavorite(slug: String, isFavorite: Boolean): List<String> {
    val others = filterNot { it == slug }

    return if (isFavorite) (listOf(slug) + others).take(MAX_FAVORITES) else others
}
