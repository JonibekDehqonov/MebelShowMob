package com.mebelshow.core.infrastructure.tracking

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.mebelshow.core.infrastructure.storage.ignoringFailure
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

private val VisitorIdKey = stringPreferencesKey("visitor_id")

/**
 * Анонимный номер этой установки приложения, как cookie visitor_id на сайте.
 * Ничего о человеке не говорит; после переустановки будет новый.
 */
internal class VisitorIds(private val settings: DataStore<Preferences>) {
    private val lock = Mutex()
    private var cached: String? = null

    /** Не сохранился (испорчен файл) — номер живёт до закрытия приложения. */
    @OptIn(ExperimentalUuidApi::class)
    suspend fun current(): String = lock.withLock {
        cached ?: run {
            val saved = ignoringFailure { settings.edit { it[VisitorIdKey] = it[VisitorIdKey] ?: Uuid.random().toString() } }

            (saved?.get(VisitorIdKey) ?: Uuid.random().toString()).also { cached = it }
        }
    }
}
