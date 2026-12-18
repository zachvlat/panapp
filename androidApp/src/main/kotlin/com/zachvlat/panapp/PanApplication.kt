package com.zachvlat.panapp

import android.app.Application
import com.zachvlat.panapp.core.network.ApiConfig
import com.zachvlat.panapp.di.initKoin

class PanApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initKoin(ApiConfig(BuildConfig.DATA_URL))
    }
}
