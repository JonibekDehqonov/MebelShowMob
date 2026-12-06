package com.mebelshow.desktop

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.mebelshow.app.App
import com.mebelshow.app.di.initKoin

/** Окно размером с телефон для разработки: запускается быстрее эмулятора. */
fun main() {
    initKoin()

    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "MebelShow",
            state = rememberWindowState(size = DpSize(390.dp, 844.dp)),
        ) {
            App()
        }
    }
}
