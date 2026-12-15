package com.mebelshow.app.di

import com.mebelshow.core.domain.Connectivity
import com.mebelshow.core.infrastructure.network.IosConnectivity
import com.mebelshow.core.infrastructure.storage.AppDirectories
import org.koin.core.module.Module
import org.koin.dsl.module
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSCachesDirectory
import platform.Foundation.NSSearchPathDirectory
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSUserDomainMask

internal actual val platformModule: Module = module {
    single {
        AppDirectories(
            cache = directory(NSCachesDirectory),
            files = directory(NSApplicationSupportDirectory),
        )
    }
    single<Connectivity> { IosConnectivity() }
}

private fun directory(kind: NSSearchPathDirectory): String =
    NSSearchPathForDirectoriesInDomains(kind, NSUserDomainMask, expandTilde = true).first() as String
