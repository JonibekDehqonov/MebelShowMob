package com.mebelshow.feature.search.domain

import com.mebelshow.core.domain.Outcome

/** Что ИИ узнал на фото: разделы каталога и цвет — по ним открывается подборка. */
data class PhotoMatch(val categories: Set<String>, val color: String?)

interface PhotoSearch {
    /**
     * @param jpeg снимок, уже уменьшенный для отправки.
     * @return null — мебели на фото не нашлось.
     */
    suspend fun find(jpeg: ByteArray): Outcome<PhotoMatch?>
}
