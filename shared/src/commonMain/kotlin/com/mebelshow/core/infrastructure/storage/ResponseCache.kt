package com.mebelshow.core.infrastructure.storage

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.mebelshow.core.domain.Outcome
import com.mebelshow.core.infrastructure.network.LanguageProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** Столько сохранённым данным верим без запроса. */
private val FreshFor = 12.hours

/** Если показать уже есть что, медленную сеть дольше не ждём. */
private val MaxWaitWithSaved = 3.seconds

/** Формат сохранённого может измениться с обновлением приложения: лишние поля не мешают. */
private val CacheJson = Json { ignoreUnknownKeys = true }

/**
 * Хранит на телефоне ответы сервера, которые редко меняются: список категорий
 * или городов. Для товаров не подходит — у них цены.
 */
internal class ResponseCache(
    private val store: DataStore<Preferences>,
    private val language: LanguageProvider,
    private val clock: Clock = Clock.System,
) {
    /**
     * @param name имя в файле, у каждого ответа своё.
     * @param fetch запрос на язык, который ему передан: под этим языком ответ и сохранится.
     */
    fun <T> response(
        name: String,
        serializer: KSerializer<T>,
        fetch: suspend (language: String) -> Outcome<T>,
    ): CachedResponse<T> = CachedResponse(name, SavedResponse.serializer(serializer), store, language, clock, fetch)
}

internal class CachedResponse<T>(
    private val name: String,
    private val serializer: KSerializer<SavedResponse<T>>,
    private val store: DataStore<Preferences>,
    private val languageProvider: LanguageProvider,
    private val clock: Clock,
    private val fetch: suspend (language: String) -> Outcome<T>,
) {
    /** Два экрана могут попросить одно и то же сразу: второй дождётся ответа для первого. */
    private val mutex = Mutex()

    /**
     * Свежие данные отдаёт без запроса. Устаревшие обновляет, а если не вышло,
     * отдаёт их же: старый список городов лучше, чем экран с ошибкой.
     *
     * @param refresh сходить на сервер, даже если данные свежие.
     */
    suspend fun get(refresh: Boolean): Outcome<T> = mutex.withLock {
        val language = languageProvider.current()
        val key = stringPreferencesKey("${name}_$language")
        val saved = read(key)

        if (saved != null && !refresh && saved.isFresh()) {
            return@withLock Outcome.Success(saved.value)
        }

        val fetched = if (saved != null && !refresh) {
            withTimeoutOrNull(MaxWaitWithSaved) { fetch(language) }
        } else {
            fetch(language)
        }

        if (fetched is Outcome.Success) {
            write(key, SavedResponse(clock.now().toEpochMilliseconds(), fetched.value))
        }

        when {
            fetched is Outcome.Success -> fetched
            saved != null -> Outcome.Success(saved.value)
            else -> checkNotNull(fetched) { "Без сохранённых данных запрос не ограничен по времени" }
        }
    }

    private fun SavedResponse<T>.isFresh(): Boolean {
        val age = clock.now() - Instant.fromEpochMilliseconds(savedAtMillis)

        // Если часы перевели назад, возраст отрицательный: такой записи тоже не верим.
        return !age.isNegative() && age < FreshFor
    }

    /** Файл мог не прочитаться, а формат — измениться. Тогда считаем, что ничего не сохранено. */
    private suspend fun read(key: Preferences.Key<String>): SavedResponse<T>? = ignoringFailure {
        store.data.first()[key]?.let { CacheJson.decodeFromString(serializer, it) }
    }

    /** Если на телефоне кончилось место, ответ всё равно нужно показать. */
    private suspend fun write(key: Preferences.Key<String>, response: SavedResponse<T>) {
        ignoringFailure {
            store.edit { it[key] = CacheJson.encodeToString(serializer, response) }
        }
    }
}

@Serializable
internal data class SavedResponse<T>(val savedAtMillis: Long, val value: T)
