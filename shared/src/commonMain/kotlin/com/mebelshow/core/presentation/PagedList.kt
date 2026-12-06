package com.mebelshow.core.presentation

import com.mebelshow.core.domain.AppError

/** Загруженная часть бесконечного списка. */
data class PagedList<out T>(
    val items: List<T>,
    /** Сколько всего на сервере, а не сколько уже загружено. */
    val total: Int,
    val tail: PagedTail,
    val isRefreshing: Boolean = false,
    /** Обновить не вышло: показан прежний список. */
    val refreshError: AppError? = null,
)

/** Что находится за последним загруженным элементом. */
sealed interface PagedTail {
    data object HasMore : PagedTail

    data object Loading : PagedTail

    /** Сама загрузка не повторяется, иначе без сети запросы шли бы без конца. */
    data class Failed(val error: AppError) : PagedTail

    data object End : PagedTail
}
