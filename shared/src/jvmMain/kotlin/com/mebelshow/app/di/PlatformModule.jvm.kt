package com.mebelshow.app.di

import com.mebelshow.core.domain.Connectivity
import com.mebelshow.core.infrastructure.network.AlwaysOnline
import com.mebelshow.core.infrastructure.storage.AppDirectories
import org.koin.core.module.Module
import org.koin.dsl.module
import java.io.File

internal actual val platformModule: Module = module {
    single {
        AppDirectories(
            cache = File(System.getProperty("java.io.tmpdir"), "mebelshow").path,
            files = File(System.getProperty("user.home"), ".mebelshow").path,
        )
    }
    single<Connectivity> { AlwaysOnline }
}
