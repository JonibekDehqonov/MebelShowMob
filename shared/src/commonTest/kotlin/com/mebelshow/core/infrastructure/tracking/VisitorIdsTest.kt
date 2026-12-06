package com.mebelshow.core.infrastructure.tracking

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.mebelshow.testing.InMemoryStore
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

class VisitorIdsTest {
    @OptIn(ExperimentalUuidApi::class)
    @Test
    fun installationKeepsOneVisitorAfterRestart() = runTest {
        val store = InMemoryStore()
        val first = VisitorIds(store).current()

        // Сервер принимает только UUID.
        Uuid.parse(first)
        // Как после перезапуска: читает другой экземпляр.
        assertEquals(first, VisitorIds(store).current())
    }

    @Test
    fun differentInstallationsAreDifferentVisitors() = runTest {
        assertNotEquals(VisitorIds(InMemoryStore()).current(), VisitorIds(InMemoryStore()).current())
    }

    @Test
    fun brokenFileStillGivesOneVisitorUntilTheAppCloses() = runTest {
        val visitors = VisitorIds(BrokenStore)

        assertEquals(visitors.current(), visitors.current())
    }

    private object BrokenStore : DataStore<Preferences> {
        override val data = flow<Preferences> { error("Файл не читается") }

        override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
            error("Файл не пишется")
    }
}
