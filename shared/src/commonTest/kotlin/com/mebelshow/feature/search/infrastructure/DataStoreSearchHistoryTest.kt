package com.mebelshow.feature.search.infrastructure

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.mebelshow.testing.InMemoryStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class DataStoreSearchHistoryTest {
    @Test
    fun orderIsKeptAfterRestart() = runTest {
        val store = InMemoryStore()
        val history = DataStoreSearchHistory(store)

        history.remember("диван")
        history.remember("угловой шкаф")
        history.remember("Диван")

        // Как после перезапуска: читает другой экземпляр.
        assertEquals(listOf("Диван", "угловой шкаф"), DataStoreSearchHistory(store).queries.first())
    }

    @Test
    fun clearForgetsEverything() = runTest {
        val history = DataStoreSearchHistory(InMemoryStore())
        history.remember("диван")

        history.clear()

        assertEquals(emptyList(), history.queries.first())
    }

    @Test
    fun brokenFileMeansNoHistory() = runTest {
        val history = DataStoreSearchHistory(BrokenStore)

        history.remember("диван")

        assertEquals(emptyList(), history.queries.first())
    }

    private object BrokenStore : DataStore<Preferences> {
        override val data = flow<Preferences> { error("Файл не читается") }

        override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
            error("Файл не пишется")
    }
}
