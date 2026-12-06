package com.mebelshow.feature.favorites.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class FavoriteListTest {
    @Test
    fun newFavoriteGoesFirstAndOnlyOnce() {
        val list = listOf("a", "b", "c")

        assertEquals(listOf("d", "a", "b", "c"), list.withFavorite("d", isFavorite = true))
        // Повторное нажатие поднимает товар наверх, а не добавляет второй раз.
        assertEquals(listOf("c", "a", "b"), list.withFavorite("c", isFavorite = true))
    }

    @Test
    fun removedFavoriteLeavesTheRestInOrder() {
        assertEquals(listOf("a", "c"), listOf("a", "b", "c").withFavorite("b", isFavorite = false))
        assertEquals(listOf("a"), listOf("a").withFavorite("x", isFavorite = false))
    }

    @Test
    fun fullListDropsTheOldest() {
        val full = List(MAX_FAVORITES) { "p$it" }

        val list = full.withFavorite("new", isFavorite = true)

        assertEquals(MAX_FAVORITES, list.size)
        assertEquals("new", list.first())
        assertEquals("p${MAX_FAVORITES - 2}", list.last())
    }
}
