package com.mebelshow.core.infrastructure.network

import com.mebelshow.core.domain.AppError
import com.mebelshow.core.domain.Outcome
import com.mebelshow.testing.fakeApi
import com.mebelshow.testing.json
import io.ktor.client.call.body
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.client.request.get
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ApiCallTest {
    @Test
    fun successfulAnswerIsParsed() = runTest {
        assertEquals(Outcome.Success(listOf(1, 2)), call { json("""{"data":[1,2]}""") })
    }

    @Test
    fun lostConnectionIsReportedAsOffline() = runTest {
        assertEquals(Outcome.Failure(AppError.Offline), call { throw IOException("no route to host") })
    }

    @Test
    fun statusCodesBecomeAppErrors() = runTest {
        listOf(
            HttpStatusCode.NotFound to AppError.NotFound,
            HttpStatusCode.UnprocessableEntity to AppError.InvalidRequest,
            HttpStatusCode.TooManyRequests to AppError.Busy,
            HttpStatusCode.ServiceUnavailable to AppError.Busy,
            HttpStatusCode.InternalServerError to AppError.Unexpected,
        ).forEach { (status, error) ->
            assertEquals(Outcome.Failure(error), call { json("""{"message":"Server text"}""", status) }, "$status")
        }
    }

    @Test
    fun htmlInsteadOfJsonDoesNotBreakTheApp() = runTest {
        val html = headersOf(HttpHeaders.ContentType, "text/html")

        assertEquals(
            Outcome.Failure(AppError.Busy),
            call { respond("<html>503</html>", HttpStatusCode.ServiceUnavailable, html) },
        )
        // Так отвечает страница входа в чужой сети Wi-Fi.
        assertEquals(
            Outcome.Failure(AppError.Unexpected),
            call { respond("<html>Wi-Fi</html>", HttpStatusCode.OK, html) },
        )
    }

    @Test
    fun unreadableAnswerIsReportedAsUnexpected() = runTest {
        assertEquals(Outcome.Failure(AppError.Unexpected), call { json("""{"data":"not a list"}""") })
    }

    @Test
    fun cancellationIsNotTurnedIntoAnError() = runTest {
        assertFailsWith<CancellationException> { call { throw CancellationException("screen closed") } }
    }

    private suspend fun call(
        answer: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData,
    ): Outcome<List<Int>> {
        val client = fakeApi(answer = answer)

        return apiCall(
            request = { client.get("numbers") },
            parse = { response -> response.body<DataEnvelope<List<Int>>>().data },
        )
    }
}
