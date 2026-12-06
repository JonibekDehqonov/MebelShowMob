package com.mebelshow.testing

import com.mebelshow.core.infrastructure.network.LanguageProvider
import com.mebelshow.core.infrastructure.network.createHttpClient
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf

internal const val TEST_API_URL = "https://example.test/api/v1"

/** Настоящий HTTP-клиент приложения, но вместо сервера отвечает [answer]. */
internal fun fakeApi(
    language: LanguageProvider = LanguageProvider { "tg" },
    answer: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData,
): HttpClient = createHttpClient(MockEngine { request -> answer(request) }, TEST_API_URL, language)

internal fun MockRequestHandleScope.json(
    content: String,
    status: HttpStatusCode = HttpStatusCode.OK,
): HttpResponseData = respond(content, status, headersOf(HttpHeaders.ContentType, "application/json"))
