package com.mebelshow.core.presentation

import androidx.compose.runtime.Composable

/** Сторона снимка для отправки: ИИ этого хватает, а телефонный снимок в 12 Мп весил бы мегабайты. */
internal const val PHOTO_MAX_SIDE = 1600

internal const val PHOTO_JPEG_QUALITY = 85

/** Что вернул выбор фото. */
internal sealed interface PickedPhoto {
    /** Снимок JPEG, уже уменьшенный до [PHOTO_MAX_SIDE]. */
    class Jpeg(val bytes: ByteArray) : PickedPhoto

    /** Файл выбрали, но открыть его не удалось. */
    data object Unreadable : PickedPhoto
}

/**
 * Выбор фото из галереи телефона. Разрешений не просит: система сама даёт
 * доступ только к выбранному снимку.
 *
 * @param onPicked null — человек передумал и ничего не выбрал.
 * @return открыть выбор; null — на этой платформе выбора фото пока нет.
 */
@Composable
internal expect fun rememberPhotoPicker(onPicked: (PickedPhoto?) -> Unit): (() -> Unit)?
