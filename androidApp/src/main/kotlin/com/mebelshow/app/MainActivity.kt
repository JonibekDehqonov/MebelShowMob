package com.mebelshow.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import org.koin.android.ext.android.inject

class MainActivity : ComponentActivity() {
    private val incomingLinks: IncomingLinks by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // После поворота экрана ссылка уже открыта — второй раз не нужно.
        if (savedInstanceState == null) {
            openSiteLink(intent)
        }
        setContent { App() }
    }

    /** Приложение уже запущено, а его открыли новой ссылкой. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openSiteLink(intent)
    }

    private fun openSiteLink(intent: Intent?) {
        val url = intent?.takeIf { it.action == Intent.ACTION_VIEW }?.dataString ?: return

        incomingLinks.open(url)
    }
}
