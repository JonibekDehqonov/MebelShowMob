package com.mebelshow.core.presentation

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

@Composable
internal actual fun rememberPlatformActions(): PlatformActions {
    val context = LocalContext.current

    return remember(context) { AndroidActions(context) }
}

private class AndroidActions(private val context: Context) : PlatformActions {
    override fun open(url: String): Boolean = start(Intent(Intent.ACTION_VIEW, Uri.parse(url)))

    override fun share(text: String) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }

        start(Intent.createChooser(send, null))
    }

    override fun copy(text: String) {
        val clipboard = context.getSystemService(ClipboardManager::class.java) ?: return

        clipboard.setPrimaryClip(ClipData.newPlainText(text, text))
    }

    private fun start(intent: Intent): Boolean = try {
        // Context может оказаться не экраном, а приложением: тогда без новой задачи Android откажет.
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
}
