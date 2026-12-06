package com.mebelshow.feature.catalog.infrastructure

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.mebelshow.core.infrastructure.storage.ignoringFailure
import com.mebelshow.feature.catalog.domain.CityChoice
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

private val CitySlug = stringPreferencesKey("city")

internal class DataStoreCityChoice(private val settings: DataStore<Preferences>) : CityChoice {
    override val slug: Flow<String?> = settings.data
        .map { it[CitySlug] }
        // Файл не читается — показываем все города, а не падаем.
        .catch { emit(null) }
        // В том же файле лежат и другие настройки: их изменения нас не касаются.
        .distinctUntilChanged()

    override suspend fun choose(slug: String?) {
        ignoringFailure {
            settings.edit { if (slug == null) it.remove(CitySlug) else it[CitySlug] = slug }
        }
    }
}
