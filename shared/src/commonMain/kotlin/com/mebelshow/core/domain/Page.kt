package com.mebelshow.core.domain

/** Часть длинного списка. */
data class Page<out T>(
    val items: List<T>,
    /** Номер следующей страницы. null — список закончился. */
    val nextPage: Int?,
    /** Сколько всего нашлось на всех страницах. */
    val total: Int,
)
