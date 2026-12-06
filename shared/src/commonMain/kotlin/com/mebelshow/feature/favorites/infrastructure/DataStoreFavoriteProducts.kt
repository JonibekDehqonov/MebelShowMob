package com.mebelshow.feature.favorites.infrastructure

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.mebelshow.core.infrastructure.storage.ignoringFailure
import com.mebelshow.feature.favorites.domain.FavoriteProducts
import com.mebelshow.feature.favorites.domain.withFavorite
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** Порядок важен, поэтому не набор строк, а одна строка: slug по одному на строку. */
private val FavoriteSlugs = stringPreferencesKey("favorites")
private const val SEPARATOR = '\n'

internal class DataStoreFavoriteProducts(private val settings: DataStore<Preferences>) : FavoriteProducts {
    override val slugs: Flow<List<String>> = settings.data
        .map { it.favorites() }
        // Файл не читается — показываем пустое избранное, а не падаем.
        .catch { emit(emptyList()) }
        // В том же файле лежат и другие настройки: их изменения нас не касаются.
        .distinctUntilChanged()

    override suspend fun setFavorite(slug: String, isFavorite: Boolean) {
        ignoringFailure {
            settings.edit { it[FavoriteSlugs] = it.favorites().withFavorite(slug, isFavorite).joinToString("$SEPARATOR") }
        }
    }

    private fun Preferences.favorites(): List<String> =
        this[FavoriteSlugs]?.split(SEPARATOR)?.filter(String::isNotEmpty).orEmpty()
}
