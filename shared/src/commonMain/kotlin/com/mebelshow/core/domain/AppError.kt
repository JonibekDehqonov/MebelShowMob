package com.mebelshow.core.domain

/** Всё, что может пойти не так, — в терминах приложения, а не HTTP. */
sealed interface AppError {
    /** Нет интернета или сервер не ответил вовремя. */
    data object Offline : AppError

    /** Товара или салона больше нет. */
    data object NotFound : AppError

    /** Слишком много запросов или сервер занят: нужно подождать и повторить. */
    data object Busy : AppError

    /**
     * Сервер не принял параметры, и такой же запрос снова не пройдёт. Например,
     * в фильтре остался город, которого уже нет: справочники пора обновить.
     */
    data object InvalidRequest : AppError

    /** Ошибка сервера или ответ, который приложение не поняло. */
    data object Unexpected : AppError
}
