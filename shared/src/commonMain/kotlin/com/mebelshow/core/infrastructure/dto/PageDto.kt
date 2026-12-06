package com.mebelshow.core.infrastructure.dto

import com.mebelshow.core.domain.Page
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Ответ Laravel с постраничным списком. */
@Serializable
internal data class PageDto<T>(val data: List<T>, val meta: PageMetaDto)

@Serializable
internal data class PageMetaDto(
    @SerialName("current_page") val currentPage: Int,
    @SerialName("last_page") val lastPage: Int,
    val total: Int,
)

internal fun <T, R> PageDto<T>.toDomain(transform: (T) -> R) = Page(
    items = data.map(transform),
    // За концом списка сервер отвечает обычной пустой страницей, а не ошибкой.
    nextPage = if (meta.currentPage < meta.lastPage) meta.currentPage + 1 else null,
    total = meta.total,
)
