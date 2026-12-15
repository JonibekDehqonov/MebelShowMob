package com.mebelshow.core.presentation

import androidx.compose.runtime.Composable

/** Выбор фото на iPhone — на этапе 9, вместе со сборкой под iOS. Пока кнопки нет. */
@Composable
internal actual fun rememberPhotoPicker(onPicked: (PickedPhoto?) -> Unit): (() -> Unit)? = null

/** Камера на iPhone — тоже на этапе 9. */
@Composable
internal actual fun rememberCameraCapture(onPicked: (PickedPhoto?) -> Unit): (() -> Unit)? = null
