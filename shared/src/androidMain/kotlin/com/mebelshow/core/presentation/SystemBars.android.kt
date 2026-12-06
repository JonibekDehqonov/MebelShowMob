package com.mebelshow.core.presentation

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

@Composable
internal actual fun LightSystemBarIcons() {
    val view = LocalView.current

    DisposableEffect(view) {
        val window = view.context.findActivity()?.window ?: return@DisposableEffect onDispose {}
        val controller = WindowCompat.getInsetsController(window, view)
        val wasLightStatusBar = controller.isAppearanceLightStatusBars
        val wasLightNavigationBar = controller.isAppearanceLightNavigationBars

        // «Светлая» строка состояния — это тёмные значки, поэтому здесь false.
        controller.isAppearanceLightStatusBars = false
        controller.isAppearanceLightNavigationBars = false

        onDispose {
            controller.isAppearanceLightStatusBars = wasLightStatusBar
            controller.isAppearanceLightNavigationBars = wasLightNavigationBar
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
