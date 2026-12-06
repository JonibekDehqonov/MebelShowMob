package com.mebelshow.feature.search.infrastructure

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.mebelshow.core.infrastructure.storage.ignoringFailure
import com.mebelshow.feature.search.domain.SearchHistory
import com.mebelshow.feature.search.domain.withQuery
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** Порядок важен, поэтому одна строка: по запросу на строку. Перевод строки в запрос не впечатать. */
private val RecentSearches = stringPreferencesKey("recent_searches")
private const val SEPARATOR = '\n'

internal class DataStoreSearchHistory(private val settings: DataStore<Preferences>) : SearchHistory {
    override val queries: Flow<List<String>> = settings.data
        .map { it.recent() }
        .catch { emit(emptyList()) }
        .distinctUntilChanged()

    override suspend fun remember(query: String) {
        ignoringFailure {
            settings.edit { it[RecentSearches] = it.recent().withQuery(query).joinToString("$SEPARATOR") }
        }
    }

    override suspend fun clear() {
        ignoringFailure { settings.edit { it.remove(RecentSearches) } }
    }

    private fun Preferences.recent(): List<String> =
        this[RecentSearches]?.split(SEPARATOR)?.filter(String::isNotBlank).orEmpty()
}
