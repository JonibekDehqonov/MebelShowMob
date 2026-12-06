package com.mebelshow.core.infrastructure.network

/** Язык, на котором нужны названия с сервера. Его могут сменить, пока приложение открыто. */
internal fun interface LanguageProvider {
    fun current(): String
}
