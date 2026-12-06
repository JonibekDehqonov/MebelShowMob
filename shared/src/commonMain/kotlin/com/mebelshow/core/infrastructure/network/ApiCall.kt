package com.mebelshow.core.infrastructure.network

import com.mebelshow.core.domain.AppError
import com.mebelshow.core.domain.Outcome
import io.ktor.client.statement.HttpResponse
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.io.IOException
import kotlinx.serialization.Serializable

/** Обёртка Laravel-ресурсов: полезные данные всегда лежат в data. */
@Serializable
internal data class DataEnvelope<T>(val data: T)

/** Единственное место, где сетевые сбои и коды HTTP превращаются в [AppError]. */
internal suspend inline fun <T> apiCall(
    request: () -> HttpResponse,
    parse: (HttpResponse) -> T,
): Outcome<T> = try {
    val response = request()

    if (response.status.isSuccess()) {
        Outcome.Success(parse(response))
    } else {
        Outcome.Failure(response.status.toAppError())
    }
} catch (exception: CancellationException) {
    // Экран закрыли — это не ошибка, корутина должна остановиться.
    throw exception
} catch (_: IOException) {
    // Сюда же попадают таймауты Ktor.
    Outcome.Failure(AppError.Offline)
} catch (_: Exception) {
    Outcome.Failure(AppError.Unexpected)
}

/**
 * Текст ошибки из ответа не берём: Laravel пишет его для разработчика
 * («Too Many Attempts.», «поля categories.0»). У приложения свои тексты.
 */
internal fun HttpStatusCode.toAppError(): AppError = when (this) {
    HttpStatusCode.NotFound -> AppError.NotFound
    HttpStatusCode.UnprocessableEntity -> AppError.InvalidRequest
    HttpStatusCode.TooManyRequests, HttpStatusCode.ServiceUnavailable -> AppError.Busy
    else -> AppError.Unexpected
}
