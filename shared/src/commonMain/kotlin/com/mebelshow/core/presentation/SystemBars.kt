package com.mebelshow.core.presentation

import androidx.compose.runtime.Composable

/**
 * Пока этот элемент на экране, значки в строке состояния и полоска жестов светлые:
 * под ними тёмный фон, как в окне фото. Уходит с экрана — прежний вид возвращается.
 */
@Composable
internal expect fun LightSystemBarIcons()
