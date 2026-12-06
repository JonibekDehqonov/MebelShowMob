package com.mebelshow.core.domain

/**
 * Результат операции, которая может не получиться. Репозитории возвращают его
 * вместо исключений — забыть про ошибку на экране не даст компилятор.
 */
sealed interface Outcome<out T> {
    data class Success<T>(val value: T) : Outcome<T>

    data class Failure(val error: AppError) : Outcome<Nothing>
}

inline fun <T, R> Outcome<T>.map(transform: (T) -> R): Outcome<R> = when (this) {
    is Outcome.Success -> Outcome.Success(transform(value))
    is Outcome.Failure -> this
}
