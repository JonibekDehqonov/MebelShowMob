package com.mebelshow.app.di

import android.content.Context
import com.mebelshow.core.domain.Connectivity
import com.mebelshow.core.infrastructure.network.AndroidConnectivity
import com.mebelshow.core.infrastructure.storage.AppDirectories
import org.koin.core.module.Module
import org.koin.dsl.module

internal actual val platformModule: Module = module {
    single {
        val context = get<Context>()

        AppDirectories(cache = context.cacheDir.path, files = context.filesDir.path)
    }
    single<Connectivity> { AndroidConnectivity(get()) }
}
