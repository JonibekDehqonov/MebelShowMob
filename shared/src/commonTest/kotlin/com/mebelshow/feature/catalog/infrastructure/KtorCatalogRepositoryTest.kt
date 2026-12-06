package com.mebelshow.feature.catalog.infrastructure

import com.mebelshow.core.domain.AppError
import com.mebelshow.core.domain.Outcome
import com.mebelshow.core.infrastructure.storage.ResponseCache
import com.mebelshow.feature.catalog.domain.Category
import com.mebelshow.feature.catalog.domain.City
import com.mebelshow.feature.catalog.domain.FilterOptions
import com.mebelshow.feature.catalog.domain.PriceLimits
import com.mebelshow.testing.InMemoryStore
import com.mebelshow.testing.TEST_API_URL
import com.mebelshow.testing.fakeApi
import com.mebelshow.testing.json
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals

class KtorCatalogRepositoryTest {
    private val requests = mutableListOf<HttpRequestData>()

    @Test
    fun categoriesAreReadFromTheCatalogApiInTheAppLanguage() = runTest {
        val repository = repository {
            // Форма настоящего ответа сервера плюс поле, которого приложение ещё не знает.
            json(
                """
                {"data":[
                  {"id":1,"name":"Диваны","slug":"divan","parent_id":null,
                   "image_url":"https://mebelshow.com/storage/divan.jpg","icon":"sofa","added_later":true},
                  {"id":2,"name":"Угловые","slug":"uglovye","parent_id":1,"image_url":null,"icon":null}
                ]}
                """,
            )
        }
        val expected = Outcome.Success(
            listOf(
                Category(1, "Диваны", "divan", null, "https://mebelshow.com/storage/divan.jpg", "sofa"),
                Category(2, "Угловые", "uglovye", 1, null, null),
            ),
        )

        assertEquals(expected, repository.categories())
        // Второй раз — уже с телефона.
        assertEquals(expected, repository.categories())

        val request = requests.single()
        assertEquals("$TEST_API_URL/catalog/categories", request.url.toString())
        assertEquals(listOf("tg"), request.headers.getAll(HttpHeaders.AcceptLanguage))
    }

    @Test
    fun listIsRequestedInTheLanguageItIsSavedUnder() = runTest {
        // Язык сменили, когда кэш его уже прочитал, а запрос ещё не ушёл.
        val repository = repository(cacheLanguage = "ru", clientLanguage = "uz") { json("""{"data":[]}""") }

        repository.cities()

        assertEquals(listOf("ru"), requests.single().headers.getAll(HttpHeaders.AcceptLanguage))
    }

    @Test
    fun citiesAreSavedSeparatelyFromCategories() = runTest {
        val repository = repository { request ->
            if (request.url.toString().endsWith("/cities")) {
                json("""{"data":[{"id":2,"name":"Худжанд","slug":"khujand"}]}""")
            } else {
                json("""{"data":[]}""")
            }
        }
        repository.categories()

        assertEquals(Outcome.Success(listOf(City(2, "Худжанд", "khujand"))), repository.cities())
    }

    @Test
    fun refreshReturnsTheLatestListAndOfflineTheSavedOne() = runTest {
        var online = true
        val repository = repository {
            if (!online) throw IOException("no route to host")
            json("""{"data":[{"id":${requests.size},"name":"Город","slug":"city"}]}""")
        }

        repository.cities()
        assertEquals(Outcome.Success(listOf(City(2, "Город", "city"))), repository.cities(refresh = true))

        online = false
        assertEquals(Outcome.Success(listOf(City(2, "Город", "city"))), repository.cities(refresh = true))
    }

    @Test
    fun filterOptionsAreAlwaysUpToDate() = runTest {
        val repository = repository {
            json("""{"data":{"materials":["МДФ"],"colors":["Белый"],"price_range":{"min":199,"max":28000}}}""")
        }
        val expected = Outcome.Success(FilterOptions(listOf("МДФ"), listOf("Белый"), PriceLimits(199, 28000)))

        assertEquals(expected, repository.filterOptions())
        assertEquals(expected, repository.filterOptions())
        assertEquals(
            List(2) { "$TEST_API_URL/catalog/filters" },
            requests.map { it.url.toString() },
        )
    }

    @Test
    fun withoutPricesThereIsNothingToLimit() = runTest {
        val repository = repository {
            json("""{"data":{"materials":[],"colors":[],"price_range":{"min":0,"max":0}}}""")
        }

        assertEquals(Outcome.Success(FilterOptions(emptyList(), emptyList(), null)), repository.filterOptions())
    }

    @Test
    fun errorReachesTheCaller() = runTest {
        val repository = repository { throw IOException("no route to host") }

        assertEquals(Outcome.Failure(AppError.Offline), repository.categories())
    }

    private fun repository(
        cacheLanguage: String = "tg",
        clientLanguage: String = "tg",
        answer: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData,
    ): KtorCatalogRepository {
        val client = fakeApi({ clientLanguage }) { request ->
            requests += request
            answer(request)
        }

        return KtorCatalogRepository(client, ResponseCache(InMemoryStore(), { cacheLanguage }))
    }
}
