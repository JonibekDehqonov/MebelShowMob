package com.mebelshow.feature.search.domain

import kotlinx.coroutines.flow.Flow

/** Недавние запросы. Хранятся только на телефоне: это подсказки, а не история для сервера. */
interface SearchHistory {
    /** Сначала последние. */
    val queries: Flow<List<String>>

    suspend fun remember(query: String)

    suspend fun clear()
}

/** Больше подсказок не помещается на экран без прокрутки. */
const val MAX_RECENT_SEARCHES = 8

/** Повтор запроса поднимает его наверх; «Диван» и «диван » — один и тот же запрос. */
fun List<String>.withQuery(query: String): List<String> {
    val clean = query.trim()
    if (clean.isEmpty()) {
        return this
    }

    return (listOf(clean) + filterNot { it.equals(clean, ignoreCase = true) }).take(MAX_RECENT_SEARCHES)
}
