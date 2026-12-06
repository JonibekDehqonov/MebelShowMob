package com.mebelshow.feature.catalog.infrastructure

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.mebelshow.testing.InMemoryStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DataStoreCityChoiceTest {
    @Test
    fun choiceIsSavedAndCanBeCleared() = runTest {
        val store = InMemoryStore()
        val choice = DataStoreCityChoice(store)
        assertNull(choice.slug.first())

        choice.choose("khujand")
        // Как после перезапуска: читает другой экземпляр.
        assertEquals("khujand", DataStoreCityChoice(store).slug.first())

        choice.choose(null)
        assertNull(choice.slug.first())
    }

    @Test
    fun brokenFileMeansAllCities() = runTest {
        val choice = DataStoreCityChoice(BrokenStore)

        choice.choose("khujand")

        assertNull(choice.slug.first())
    }

    private object BrokenStore : DataStore<Preferences> {
        override val data = flow<Preferences> { error("Файл не читается") }

        override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
            error("Файл не пишется")
    }
}
