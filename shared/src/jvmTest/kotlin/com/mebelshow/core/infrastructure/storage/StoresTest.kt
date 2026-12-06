package com.mebelshow.core.infrastructure.storage

import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Настоящие файлы на диске. */
class StoresTest {
    private val root = createTempDirectory("mebelshow-stores").toFile()
    private val cache = File(root, "cache")
    private val files = File(root, "files")
    private val directories = AppDirectories(cache = cache.path, files = files.path)
    private val key = stringPreferencesKey("key")

    @AfterTest
    fun tearDown() {
        root.deleteRecursively()
    }

    @Test
    fun missingFoldersAreCreated() = runBlocking {
        val store = createCacheStore(directories)

        store.edit { it[key] = "value" }

        assertEquals("value", store.data.first()[key])
        assertTrue(File(cache, "responses.preferences_pb").length() > 0)
    }

    @Test
    fun settingsAreNotKeptInTheCacheFolder() = runBlocking {
        createSettingsStore(directories).edit { it[key] = "value" }

        assertTrue(File(files, "settings.preferences_pb").length() > 0)
        assertTrue(cache.listFiles().isNullOrEmpty())
    }

    @Test
    fun corruptedFileIsReplacedWithAnEmptyOne() = runBlocking {
        cache.mkdirs()
        File(cache, "responses.preferences_pb").writeText("not a protobuf file")
        val store = createCacheStore(directories)

        assertEquals(emptyPreferences(), store.data.first())

        store.edit { it[key] = "value" }
        assertEquals("value", store.data.first()[key])
    }
}
