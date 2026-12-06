package com.mebelshow.core.infrastructure.network

import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
import java.util.Locale

internal actual fun platformHttpEngine(): HttpClientEngine = OkHttp.create()

internal actual fun systemLanguage(): String = Locale.getDefault().language

internal actual fun platformUserAgent(): String {
    // Скобки и точка с запятой в названии модели сломали бы разбор строки.
    val model = android.os.Build.MODEL.filterNot { it in "();" }.trim()

    return "Mozilla/5.0 (Linux; Android ${android.os.Build.VERSION.RELEASE}; $model) MebelShowApp Mobile"
}
