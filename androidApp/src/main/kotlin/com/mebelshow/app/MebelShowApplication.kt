package com.mebelshow.app

import android.app.Application
import com.mebelshow.app.di.initKoin
import org.koin.android.ext.koin.androidContext

class MebelShowApplication : Application() {
    override fun onCreate() {
        super.onCreate()

        initKoin { androidContext(this@MebelShowApplication) }
    }
}
