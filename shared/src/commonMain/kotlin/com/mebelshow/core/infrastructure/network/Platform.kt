package com.mebelshow.core.infrastructure.network

import io.ktor.client.engine.HttpClientEngine

internal expect fun platformHttpEngine(): HttpClientEngine

/** Код языка телефона: ru, tg, uz… Неизвестный язык сервер сам заменит на основной. */
internal expect fun systemLanguage(): String

/**
 * User-Agent для статистики: сайт считает людьми только тех, кто представляется
 * браузером («Mozilla/5.0 …»), а по «Android … Mobile» определяет телефон.
 */
internal expect fun platformUserAgent(): String
