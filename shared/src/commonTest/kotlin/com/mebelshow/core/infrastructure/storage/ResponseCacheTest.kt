package com.mebelshow.core.infrastructure.storage

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.mebelshow.core.domain.AppError
import com.mebelshow.core.domain.Outcome
import com.mebelshow.testing.InMemoryStore
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlinx.serialization.builtins.serializer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class ResponseCacheTest {
    private val clock = FakeClock()
    private val store = InMemoryStore()
    private var language = "ru"

    /** Что ответит сервер и какие языки у него спросили. */
    private var answer: suspend () -> Outcome<String> = { Outcome.Success("server 1") }
    private val requests = mutableListOf<String>()

    @Test
    fun freshResponseIsReadWithoutARequest() = runTest {
        response().get(refresh = false)
        answerWith("server 2")
        clock.time += 11.hours

        // Новый объект, как после перезапуска приложения.
        assertEquals(Outcome.Success("server 1"), response().get(refresh = false))
        assertEquals(1, requests.size)
    }

    @Test
    fun oldResponseIsUpdated() = runTest {
        response().get(refresh = false)
        answerWith("server 2")
        clock.time += 12.hours

        assertEquals(Outcome.Success("server 2"), response().get(refresh = false))
        assertEquals(Outcome.Success("server 2"), response().get(refresh = false))
        assertEquals(2, requests.size)
    }

    @Test
    fun oldResponseIsBetterThanAnError() = runTest {
        response().get(refresh = false)
        answer = { Outcome.Failure(AppError.Offline) }
        clock.time += 100.hours

        assertEquals(Outcome.Success("server 1"), response().get(refresh = false))
        assertEquals(2, requests.size)
    }

    @Test
    fun slowNetworkDoesNotHideWhatIsAlreadySaved() = runTest {
        response().get(refresh = false)
        clock.time += 12.hours
        answerWith("server 2", after = 20.seconds)

        assertEquals(Outcome.Success("server 1"), response().get(refresh = false))
        assertEquals(3.seconds.inWholeMilliseconds, currentTime)
    }

    @Test
    fun firstRequestIsNotCutShort() = runTest {
        answerWith("server 1", after = 15.seconds)

        assertEquals(Outcome.Success("server 1"), response().get(refresh = false))
    }

    @Test
    fun refreshAsksTheServerAndWaitsForIt() = runTest {
        response().get(refresh = false)
        answerWith("server 2", after = 15.seconds)

        assertEquals(Outcome.Success("server 2"), response().get(refresh = true))
        assertEquals(Outcome.Success("server 2"), response().get(refresh = false))
    }

    @Test
    fun errorIsReturnedWhenNothingIsSavedAndIsNotRemembered() = runTest {
        answer = { Outcome.Failure(AppError.Busy) }
        assertEquals(Outcome.Failure(AppError.Busy), response().get(refresh = false))

        answerWith("server 1")
        assertEquals(Outcome.Success("server 1"), response().get(refresh = false))
    }

    @Test
    fun everyLanguageIsSavedSeparately() = runTest {
        val response = response()
        response.get(refresh = false)

        language = "uz"
        answerWith("uz server")
        assertEquals(Outcome.Success("uz server"), response.get(refresh = false))

        language = "ru"
        assertEquals(Outcome.Success("server 1"), response.get(refresh = false))
        assertEquals(listOf("ru", "uz"), requests)
    }

    @Test
    fun languageChangedDuringTheRequestDoesNotMixAnswers() = runTest {
        answer = {
            language = "uz"
            Outcome.Success("ru server")
        }
        response().get(refresh = false)

        answerWith("uz server")
        assertEquals(Outcome.Success("uz server"), response().get(refresh = false))
        assertEquals(listOf("ru", "uz"), requests)
    }

    @Test
    fun differentResponsesDoNotMix() = runTest {
        response("categories").get(refresh = false)
        answerWith("cities")

        assertEquals(Outcome.Success("cities"), response("cities").get(refresh = false))
        assertEquals(Outcome.Success("server 1"), response("categories").get(refresh = false))
    }

    @Test
    fun simultaneousCallsMakeOneRequest() = runTest {
        answerWith("server 1", after = 1.seconds)
        val response = response()

        val results = List(3) { async { response.get(refresh = false) } }.awaitAll()

        assertEquals(List(3) { Outcome.Success("server 1") }, results)
        assertEquals(1, requests.size)
    }

    @Test
    fun responseSavedInAnotherFormatIsLoadedAgain() = runTest {
        store.edit { it[stringPreferencesKey("name_ru")] = """{"old":"format"}""" }

        assertEquals(Outcome.Success("server 1"), response().get(refresh = false))
    }

    @Test
    fun responseFromTheFutureIsNotTrusted() = runTest {
        response().get(refresh = false)
        answerWith("server 2")
        clock.time -= 1.hours

        assertEquals(Outcome.Success("server 2"), response().get(refresh = false))
    }

    @Test
    fun brokenStorageDoesNotHideTheAnswer() = runTest {
        val broken = object : DataStore<Preferences> {
            override val data: Flow<Preferences> = flow { throw IOException("cannot read") }

            override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
                throw IOException("no space left")
        }

        assertEquals(Outcome.Success("server 1"), response(store = broken).get(refresh = false))
    }

    private fun answerWith(value: String, after: Duration = 0.seconds) {
        answer = {
            delay(after)
            Outcome.Success(value)
        }
    }

    private fun response(name: String = "name", store: DataStore<Preferences> = this.store) =
        ResponseCache(store, { language }, clock).response(name, String.serializer()) { requested ->
            requests += requested
            answer()
        }

    private class FakeClock(var time: Instant = Instant.fromEpochSeconds(1_800_000_000)) : Clock {
        override fun now(): Instant = time
    }
}
