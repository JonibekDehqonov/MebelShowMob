package com.mebelshow.feature.store.infrastructure

import com.mebelshow.core.domain.AppError
import com.mebelshow.core.domain.Outcome
import com.mebelshow.core.domain.Page
import com.mebelshow.feature.store.domain.Store
import com.mebelshow.testing.TEST_API_URL
import com.mebelshow.testing.fakeApi
import com.mebelshow.testing.json
import io.ktor.http.HttpStatusCode
import io.ktor.http.Url
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class KtorStoreRepositoryTest {
    private val urls = mutableListOf<Url>()

    private val store = Store(
        id = 8,
        slug = "arzon",
        name = "Arzon",
        logoUrl = null,
        coverUrl = null,
        city = "Душанбе",
        branchCount = 1,
        productsCount = 9,
        shareUrl = "https://mebelshow.com/dokon/arzon",
    )

    @Test
    fun storesAreReadForTheChosenCities() = runTest {
        val repository = repository(
            """{"data":[{$FIELDS}],"meta":{"current_page":1,"last_page":1,"total":1}}""",
        )

        val result = repository.stores(cities = setOf("dushanbe", "khujand"))

        assertEquals(Outcome.Success(Page(listOf(store), nextPage = null, total = 1)), result)
        assertEquals("/api/v1/catalog/stores", urls.single().encodedPath)
        assertEquals(listOf("dushanbe", "khujand"), urls.single().parameters.getAll("cities[]"))
        assertEquals("1", urls.single().parameters["page"])
    }

    @Test
    fun fieldsTheServerDidNotCountAreUnknownRatherThanZero() = runTest {
        val repository = repository(
            """
            {"data":[{"id":8,"name":"Arzon","slug":"arzon","logo_url":null,"cover_url":null,
              "url":"https://mebelshow.com/dokon/arzon"}],
             "meta":{"current_page":1,"last_page":1,"total":1}}
            """,
        )

        val result = repository.stores() as Outcome.Success

        assertEquals(store.copy(city = null, branchCount = null, productsCount = null), result.value.items.single())
    }

    @Test
    fun storePageIsRead() = runTest {
        val repository = repository(
            """
            {"data":{$FIELDS,"description":" ",
              "branches":[{"id":10,"city_id":1,"city":"Душанбе","address":"Рынок","working_hours":null,
                "latitude":38.5,"longitude":68.7,"map_url":null,"contacts":[]}],
              "contacts":[{"id":18,"type":"instagram","value":"arzon","label":null,"is_primary":false,
                "url":"https://instagram.com/arzon"}]}}
            """,
        )

        val details = (repository.store("arzon") as Outcome.Success).value

        assertEquals("$TEST_API_URL/catalog/stores/arzon", urls.single().toString())
        assertEquals(store, details.store)
        assertEquals(null, details.description)
        assertEquals("Рынок", details.branches.single().address)
        assertEquals("https://instagram.com/arzon", details.contacts.single().url)
    }

    @Test
    fun slugCannotLeadToAnotherAddress() = runTest {
        repository("{}").store("../products")

        assertEquals("/api/v1/catalog/stores/..%2Fproducts", urls.single().encodedPath)
    }

    @Test
    fun cityThatNoLongerExistsIsAnInvalidRequest() = runTest {
        val repository = repository("""{"message":"cities.0"}""", HttpStatusCode.UnprocessableEntity)

        assertEquals(Outcome.Failure(AppError.InvalidRequest), repository.stores(setOf("removed")))
    }

    private fun repository(answer: String, status: HttpStatusCode = HttpStatusCode.OK) = KtorStoreRepository(
        fakeApi { request ->
            urls += request.url
            json(answer, status)
        },
    )

    private companion object {
        const val FIELDS = """"id":8,"name":"Arzon","slug":"arzon","logo_url":null,"cover_url":null,
            "city":"Душанбе","branch_count":1,"products_count":9,"url":"https://mebelshow.com/dokon/arzon""""
    }
}
