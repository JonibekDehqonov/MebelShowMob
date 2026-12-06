package com.mebelshow.app.di

import com.mebelshow.app.IncomingLinks
import com.mebelshow.core.domain.Tracker
import com.mebelshow.core.infrastructure.network.LanguageProvider
import com.mebelshow.core.infrastructure.network.createHttpClient
import com.mebelshow.core.infrastructure.network.platformHttpEngine
import com.mebelshow.core.infrastructure.network.platformUserAgent
import com.mebelshow.core.infrastructure.network.systemLanguage
import com.mebelshow.core.infrastructure.storage.ResponseCache
import com.mebelshow.core.infrastructure.storage.createCacheStore
import com.mebelshow.core.infrastructure.storage.createSettingsStore
import com.mebelshow.core.infrastructure.tracking.KtorTracker
import com.mebelshow.core.infrastructure.tracking.VisitorIds
import com.mebelshow.feature.assistant.di.assistantModule
import com.mebelshow.feature.catalog.di.catalogModule
import com.mebelshow.feature.favorites.di.favoritesModule
import com.mebelshow.feature.product.di.productModule
import com.mebelshow.feature.search.di.searchModule
import com.mebelshow.feature.store.di.storeModule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.core.context.startKoin
import org.koin.dsl.KoinAppDeclaration
import org.koin.dsl.module

private const val API_BASE_URL = "https://mebelshow.com/api/v1"

private val coreModule = module {
    single { LanguageProvider(::systemLanguage) }
    single { createHttpClient(platformHttpEngine(), API_BASE_URL, get()) }
    // Файл кэша открывает только ResponseCache: второй DataStore для того же файла упадёт.
    single { ResponseCache(createCacheStore(get()), get()) }
    single { createSettingsStore(get()) }
    single { IncomingLinks() }
    // Своя область: событие уходит, даже если экран уже закрыли.
    single<Tracker> {
        KtorTracker(get(), VisitorIds(get()), platformUserAgent(), CoroutineScope(SupervisorJob() + Dispatchers.Default))
    }
}

/** У каждой функции свой модуль; новую функцию достаточно добавить сюда. */
internal val appModules =
    listOf(platformModule, coreModule, catalogModule, productModule, storeModule, favoritesModule, searchModule, assistantModule)

/** Вызывается один раз при запуске. [platform] — настройки платформы, например контекст Android. */
fun initKoin(platform: KoinAppDeclaration = {}) {
    startKoin {
        platform()
        modules(appModules)
    }
}
