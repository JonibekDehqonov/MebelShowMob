package com.mebelshow.app

import androidx.compose.ui.window.ComposeUIViewController
import platform.UIKit.UIViewController

/** Точка входа для iosApp. До неё Swift один раз вызывает initKoin. */
@Suppress("FunctionName")
fun MainViewController(): UIViewController = ComposeUIViewController { App() }
