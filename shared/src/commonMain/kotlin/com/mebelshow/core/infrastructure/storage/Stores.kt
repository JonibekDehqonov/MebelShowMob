package com.mebelshow.core.infrastructure.storage

import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import okio.Path.Companion.toPath

/**
 * @param cache папка, которую система может очистить, когда на телефоне мало места.
 * @param files папка для того, что выбрал покупатель: она пропадает только вместе с приложением.
 */
internal class AppDirectories(val cache: String, val files: String)

/** Сохранённые ответы сервера. Потерять их не страшно. */
internal fun createCacheStore(directories: AppDirectories): DataStore<Preferences> =
    createStore(directories.cache, "responses.preferences_pb")

/** Выбор покупателя, например город. */
internal fun createSettingsStore(directories: AppDirectories): DataStore<Preferences> =
    createStore(directories.files, "settings.preferences_pb")

/** Испорченный файл заменяется пустым: иначе приложение не открылось бы вовсе. */
private fun createStore(directory: String, fileName: String): DataStore<Preferences> =
    PreferenceDataStoreFactory.createWithPath(
        corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
        produceFile = { directory.toPath() / fileName },
    )
