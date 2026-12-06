package com.mebelshow.core.infrastructure.storage

import kotlinx.coroutines.CancellationException

/**
 * Для данных, без которых приложение должно работать дальше: файл мог
 * испортиться, а место на телефоне — закончиться. При ошибке возвращает null.
 */
internal suspend fun <T> ignoringFailure(action: suspend () -> T): T? = try {
    action()
} catch (exception: CancellationException) {
    throw exception
} catch (_: Exception) {
    null
}
