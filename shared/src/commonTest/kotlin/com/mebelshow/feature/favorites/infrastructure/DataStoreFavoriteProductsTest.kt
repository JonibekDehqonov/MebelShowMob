package com.mebelshow.feature.favorites.infrastructure

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.mebelshow.testing.InMemoryStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class DataStoreFavoriteProductsTest {
    @Test
    fun orderIsKeptAfterRestart() = runTest {
        val store = InMemoryStore()
        val favorites = DataStoreFavoriteProducts(store)
        assertEquals(emptyList(), favorites.slugs.first())

        favorites.setFavorite("divan", isFavorite = true)
        favorites.setFavorite("kreslo", isFavorite = true)
        favorites.setFavorite("stol", isFavorite = true)
        favorites.setFavorite("kreslo", isFavorite = false)

        // Как после перезапуска: читает другой экземпляр.
        assertEquals(listOf("stol", "divan"), DataStoreFavoriteProducts(store).slugs.first())
    }

    @Test
    fun brokenFileMeansNoFavorites() = runTest {
        val favorites = DataStoreFavoriteProducts(BrokenStore)

        favorites.setFavorite("divan", isFavorite = true)

        assertEquals(emptyList(), favorites.slugs.first())
    }

    private object BrokenStore : DataStore<Preferences> {
        override val data = flow<Preferences> { error("Файл не читается") }

        override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
            error("Файл не пишется")
    }
}
