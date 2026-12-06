package com.mebelshow.core.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf

/** То, что за приложение делает телефон: открыть ссылку, поделиться, скопировать. */
interface PlatformActions {
    /**
     * Звонок, мессенджер, карта или сайт — по ссылке tel:, https: и других видов.
     *
     * @return false, если открыть нечем: на планшете без звонилки tel: ведёт в никуда.
     */
    fun open(url: String): Boolean

    /** Системное окно «Поделиться». */
    fun share(text: String)

    fun copy(text: String)
}

/** null — настоящие действия телефона. Тесты подставляют сюда свои. */
val LocalPlatformActions = staticCompositionLocalOf<PlatformActions?> { null }

@Composable
fun platformActions(): PlatformActions = LocalPlatformActions.current ?: rememberPlatformActions()

@Composable
internal expect fun rememberPlatformActions(): PlatformActions
