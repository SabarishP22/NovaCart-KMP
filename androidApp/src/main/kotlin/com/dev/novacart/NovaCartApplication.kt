package com.dev.novacart

import android.app.Application
import com.dev.novacart.data.local.androidPlatformModule
import com.dev.novacart.di.initNovaCart

/** Starts dependency injection before any activity is created. */
class NovaCartApplication : Application() {
    /** Initialises Koin with the Android platform module. */
    override fun onCreate() {
        super.onCreate()
        initNovaCart(androidPlatformModule(this))
    }
}
