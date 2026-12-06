package com.mebelshow.core.presentation

import androidx.compose.runtime.Composable

/** Выбор фото на iPhone — на этапе 9, вместе со сборкой под iOS. Пока кнопки нет. */
@Composable
internal actual fun rememberPhotoPicker(onPicked: (PickedPhoto?) -> Unit): (() -> Unit)? = null
