package com.daytrace.app

import android.app.Application
import com.daytrace.app.di.initKoin
import org.koin.android.ext.koin.androidContext

class DaytraceApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initKoin { androidContext(this@DaytraceApplication) }
    }
}
