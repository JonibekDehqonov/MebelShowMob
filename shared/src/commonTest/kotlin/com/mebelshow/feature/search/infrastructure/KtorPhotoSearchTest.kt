package com.mebelshow.feature.search.infrastructure

import com.mebelshow.core.domain.Outcome
import com.mebelshow.feature.search.domain.PhotoMatch
import com.mebelshow.testing.TEST_API_URL
import com.mebelshow.testing.fakeApi
import com.mebelshow.testing.json
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.HttpMethod
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class KtorPhotoSearchTest {
    @Test
    fun photoIsSentAsAJpegFile() = runTest {
        val bodies = mutableListOf<String>()
        val search = KtorPhotoSearch(
            fakeApi { request ->
                assertEquals(HttpMethod.Post, request.method)
                assertEquals("$TEST_API_URL/catalog/search/photo", request.url.toString())
                assertTrue(request.body.contentType.toString().startsWith("multipart/form-data"))
                bodies += request.body.toByteArray().decodeToString()
                json("""{"data":{"categories":["divany","kresla"],"color":"seryj"}}""")
            },
        )

        val result = search.find("JPEG-BYTES".encodeToByteArray())

        assertEquals(Outcome.Success(PhotoMatch(setOf("divany", "kresla"), "seryj")), result)
        val body = bodies.single()
        assertTrue("name=photo" in body || "name=\"photo\"" in body, body)
        assertTrue("filename=\"photo.jpg\"" in body, body)
        assertTrue("Content-Type: image/jpeg" in body, body)
        assertTrue("JPEG-BYTES" in body, body)
    }

    @Test
    fun unrecognisedPhotoMeansNoMatch() = runTest {
        listOf(
            """{"data":null}""",
            """{"data":{"categories":[],"color":null}}""",
            """{"data":{"categories":[],"color":" "}}""",
        ).forEach { answer ->
            val search = KtorPhotoSearch(fakeApi { json(answer) })

            assertEquals(Outcome.Success(null), search.find(byteArrayOf(1)), answer)
        }
    }

    @Test
    fun colorAloneIsAMatch() = runTest {
        val search = KtorPhotoSearch(fakeApi { json("""{"data":{"categories":[],"color":"belyj"}}""") })

        assertEquals(Outcome.Success(PhotoMatch(emptySet(), "belyj")), search.find(byteArrayOf(1)))
    }
}
