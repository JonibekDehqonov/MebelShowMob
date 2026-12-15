package com.mebelshow.core.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import platform.UIKit.UIApplication
import platform.UIKit.UIStatusBarStyleLightContent

/**
 * Белые значки строки состояния, пока открыт этот экран (например, просмотр фото на тёмном фоне).
 * Работает, только если в Info.plist UIViewControllerBasedStatusBarAppearance = NO —
 * иначе iOS берёт цвет у UIViewController, а Compose его не задаёт.
 */
@Suppress("DEPRECATION")
@Composable
internal actual fun LightSystemBarIcons() {
    DisposableEffect(Unit) {
        val application = UIApplication.sharedApplication
        val previous = application.statusBarStyle

        application.setStatusBarStyle(UIStatusBarStyleLightContent, animated = true)

        onDispose { application.setStatusBarStyle(previous, animated = true) }
    }
}
