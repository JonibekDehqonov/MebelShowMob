package com.mebelshow.core.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection

/** Компьютер нужен только для разработки: «Поделиться» здесь просто копирует текст. */
@Composable
internal actual fun rememberPlatformActions(): PlatformActions {
    val uriHandler = LocalUriHandler.current

    return remember(uriHandler) { DesktopActions(uriHandler) }
}

private class DesktopActions(private val uriHandler: UriHandler) : PlatformActions {
    override fun open(url: String): Boolean = runCatching { uriHandler.openUri(url) }.isSuccess

    override fun share(text: String) = copy(text)

    override fun copy(text: String) {
        Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null)
    }
}
