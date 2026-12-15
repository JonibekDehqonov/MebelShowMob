package com.mebelshow.app

import androidx.compose.ui.window.ComposeUIViewController
import com.mebelshow.app.di.initKoin
import org.koin.mp.KoinPlatform
import platform.UIKit.UIViewController

/** Точка входа для iosApp. До неё Swift один раз вызывает [startKoin]. */
@Suppress("FunctionName")
fun MainViewController(): UIViewController = ComposeUIViewController { App() }

/** Для Swift: initKoin с лямбдой по умолчанию из Swift вызвать неудобно. */
fun startKoin() = initKoin()

/**
 * Ссылка на сайт, которой открыли приложение (Universal Link или .onOpenURL в SwiftUI).
 * То же, что MainActivity делает на Android: экраны откроют её, когда будут готовы.
 */
fun openIncomingLink(url: String) {
    KoinPlatform.getKoin().get<IncomingLinks>().open(url)
}
