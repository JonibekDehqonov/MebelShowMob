package com.mebelshow.core.infrastructure.network

import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
import java.util.Locale

internal actual fun platformHttpEngine(): HttpClientEngine = OkHttp.create()

internal actual fun systemLanguage(): String = Locale.getDefault().language

/** Окно на компьютере — для разработки, но и оно не должно выглядеть ботом. */
internal actual fun platformUserAgent(): String = "Mozilla/5.0 (${System.getProperty("os.name")}) MebelShowApp"
