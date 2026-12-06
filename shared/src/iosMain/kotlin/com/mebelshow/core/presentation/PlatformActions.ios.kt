package com.mebelshow.core.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.Foundation.NSURL
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIPasteboard
import platform.UIKit.UIViewController
import platform.UIKit.popoverPresentationController

@Composable
internal actual fun rememberPlatformActions(): PlatformActions = remember { IosActions() }

private class IosActions : PlatformActions {
    override fun open(url: String): Boolean {
        val target = NSURL.URLWithString(url) ?: return false
        val application = UIApplication.sharedApplication

        if (!application.canOpenURL(target)) {
            return false
        }

        application.openURL(target, options = emptyMap<Any?, Any?>(), completionHandler = null)
        return true
    }

    override fun share(text: String) {
        val presenter = topController() ?: return
        val sheet = UIActivityViewController(activityItems = listOf(text), applicationActivities = null)

        // На iPad окно «Поделиться» без привязки к месту на экране падает.
        sheet.popoverPresentationController?.sourceView = presenter.view
        presenter.presentViewController(sheet, animated = true, completion = null)
    }

    override fun copy(text: String) {
        UIPasteboard.generalPasteboard.string = text
    }

    /** Показывать окно нужно поверх того экрана, что открыт сейчас. */
    private fun topController(): UIViewController? {
        var controller = UIApplication.sharedApplication.keyWindow?.rootViewController

        while (controller?.presentedViewController != null) {
            controller = controller.presentedViewController
        }

        return controller
    }
}
