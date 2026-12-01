package com.daytrace.app.di

import com.daytrace.app.AppViewModel
import com.daytrace.app.data.local.DaytraceDatabase
import com.daytrace.app.data.settings.SettingsRepository
import com.daytrace.app.ui.settings.SettingsViewModel
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.KoinAppDeclaration
import org.koin.dsl.module

/** Provides `RoomDatabase.Builder<DaytraceDatabase>`, `DataStore<Preferences>` and other platform pieces. */
expect val platformModule: Module

private val dataModule = module {
    single { get<DaytraceDatabase>().taskDao() }
    singleOf(::SettingsRepository)
}

private val viewModelModule = module {
    viewModelOf(::AppViewModel)
    viewModelOf(::SettingsViewModel)
}

fun initKoin(config: KoinAppDeclaration? = null) {
    startKoin {
        config?.invoke(this)
        modules(platformModule, dataModule, viewModelModule)
    }
}
