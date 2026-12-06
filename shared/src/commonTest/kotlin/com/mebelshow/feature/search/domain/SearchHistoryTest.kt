package com.mebelshow.feature.search.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class SearchHistoryTest {
    @Test
    fun repeatedQueryMovesToTheTopOnce() {
        assertEquals(listOf("Диван", "шкаф"), listOf("шкаф", "диван").withQuery(" Диван "))
    }

    @Test
    fun blankQueryIsNotRemembered() {
        assertEquals(listOf("шкаф"), listOf("шкаф").withQuery("   "))
    }

    @Test
    fun oldestQueryIsForgottenPastTheLimit() {
        val full = (1..MAX_RECENT_SEARCHES).map { "запрос $it" }

        val result = full.withQuery("новый")

        assertEquals(MAX_RECENT_SEARCHES, result.size)
        assertEquals("новый", result.first())
        assertEquals("запрос ${MAX_RECENT_SEARCHES - 1}", result.last())
    }
}
