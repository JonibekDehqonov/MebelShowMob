package com.mebelshow.core.infrastructure.network

import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.header
import io.ktor.http.HttpHeaders
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

private const val CONNECT_TIMEOUT_MS = 10_000L
private const val REQUEST_TIMEOUT_MS = 20_000L

/** Сервер может добавить новые поля — установленные версии приложения не должны от этого падать. */
private val ApiJson = Json { ignoreUnknownKeys = true }

internal fun createHttpClient(
    engine: HttpClientEngine,
    baseUrl: String,
    language: LanguageProvider,
): HttpClient = HttpClient(engine) {
    // Сам добавляет Accept: application/json.
    install(ContentNegotiation) { json(ApiJson) }
    install(HttpTimeout) {
        connectTimeoutMillis = CONNECT_TIMEOUT_MS
        requestTimeoutMillis = REQUEST_TIMEOUT_MS
    }
    defaultRequest {
        // Косая черта в конце обязательна: иначе Ktor отбросит последнюю часть пути.
        url(baseUrl.trimEnd('/') + "/")
        // Запрос может задать язык сам: тогда второй заголовок не нужен.
        if (!headers.contains(HttpHeaders.AcceptLanguage)) {
            header(HttpHeaders.AcceptLanguage, language.current())
        }
    }
}
