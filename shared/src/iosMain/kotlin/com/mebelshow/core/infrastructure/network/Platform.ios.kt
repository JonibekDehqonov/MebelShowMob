package com.mebelshow.core.infrastructure.network

import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.darwin.Darwin
import platform.Foundation.NSLocale
import platform.Foundation.preferredLanguages

internal actual fun platformHttpEngine(): HttpClientEngine = Darwin.create()

internal actual fun systemLanguage(): String =
    (NSLocale.preferredLanguages.firstOrNull() as? String)?.substringBefore('-') ?: "ru"

internal actual fun platformUserAgent(): String {
    val device = platform.UIKit.UIDevice.currentDevice

    return "Mozilla/5.0 (iPhone; CPU iPhone OS ${device.systemVersion.replace('.', '_')} like Mac OS X) MebelShowApp Mobile"
}
