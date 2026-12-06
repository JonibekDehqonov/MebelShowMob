package com.mebelshow.core.infrastructure.tracking

import com.mebelshow.core.domain.ContactType
import com.mebelshow.core.domain.TrackedEvent
import com.mebelshow.testing.InMemoryStore
import com.mebelshow.testing.TEST_API_URL
import com.mebelshow.testing.fakeApi
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlin.test.Test
import kotlin.test.assertEquals

class KtorTrackerTest {
    private val requests = mutableListOf<Pair<HttpRequestData, String>>()
    private val visitors = VisitorIds(InMemoryStore())
    private val sending = SupervisorJob()
    private val tracker = KtorTracker(
        client = fakeApi { request ->
            requests += request to request.body.toByteArray().decodeToString()
            respond("", HttpStatusCode.NoContent)
        },
        visitors = visitors,
        userAgent = USER_AGENT,
        scope = CoroutineScope(sending),
    )

    /** События уходят в фоне: ждём, пока всё отправится. */
    private suspend fun sent(): List<Pair<HttpRequestData, String>> {
        sending.children.forEach { it.join() }

        return requests
    }

    @Test
    fun productViewIsSentAsAVisitToTheProductPage() = runTest {
        tracker.track(TrackedEvent.ProductViewed(productId = 7, slug = "divan-milan", storeId = 19))

        val (request, body) = sent().single()
        assertEquals(HttpMethod.Post, request.method)
        assertEquals("$TEST_API_URL/catalog/track/view", request.url.toString())
        assertEquals(visitors.current(), request.headers[VISITOR_HEADER])
        assertEquals(USER_AGENT, request.headers[HttpHeaders.UserAgent])
        assertJson("""{"route":"product","path":"/mahsulot/divan-milan","product_id":7,"store_id":19}""", body)
    }

    @Test
    fun storeViewIsSentAsAVisitToTheStorePage() = runTest {
        tracker.track(TrackedEvent.StoreViewed(storeId = 19, slug = "armon"))

        assertJson("""{"route":"store","path":"/dokon/armon","store_id":19}""", sent().single().second)
    }

    @Test
    fun contactClickIsSentWithTheSiteName() = runTest {
        tracker.track(TrackedEvent.ContactClicked(ContactType.WhatsApp, storeId = 19, productId = 7))

        val (request, body) = sent().single()
        assertEquals("$TEST_API_URL/catalog/track/contact", request.url.toString())
        assertJson("""{"type":"whatsapp","store_id":19,"product_id":7}""", body)
    }

    @Test
    fun contactOfAnUnknownTypeIsNotSent() = runTest {
        tracker.track(TrackedEvent.ContactClicked(ContactType.Other, storeId = 19))

        assertEquals(emptyList(), sent())
    }

    @Test
    fun allEventsComeFromOneVisitor() = runTest {
        tracker.track(TrackedEvent.StoreViewed(storeId = 19, slug = "armon"))
        tracker.track(TrackedEvent.ContactClicked(ContactType.Phone, storeId = 19))

        assertEquals(1, sent().map { it.first.headers[VISITOR_HEADER] }.toSet().size)
    }

    private fun assertJson(expected: String, actual: String) =
        assertEquals<JsonElement>(Json.parseToJsonElement(expected), Json.parseToJsonElement(actual))

    private companion object {
        const val USER_AGENT = "Mozilla/5.0 (Linux; Android 14; Test) MebelShowApp Mobile"
    }
}
