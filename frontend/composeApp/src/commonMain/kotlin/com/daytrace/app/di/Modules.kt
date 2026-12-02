package com.daytrace.app.di

import com.daytrace.app.AppViewModel
import com.daytrace.app.data.local.DaytraceDatabase
import com.daytrace.app.data.settings.SettingsRepository
import com.daytrace.app.data.event.EventRepository
import com.daytrace.app.data.task.TaskRepository
import com.daytrace.app.domain.time.CurrentDateProvider
import com.daytrace.app.ui.settings.SettingsViewModel
import com.daytrace.app.ui.tasks.TasksViewModel
import com.daytrace.app.ui.today.TodayViewModel
import kotlinx.datetime.Clock
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.KoinAppDeclaration
import org.koin.dsl.module

/** Provides `DaytraceDatabase`, `DataStore<Preferences>` and other platform pieces. */
expect val platformModule: Module

private val coreModule = module {
    single<Clock> { Clock.System }
    single { CurrentDateProvider(get()) }
}

private val dataModule = module {
    single { get<DaytraceDatabase>().taskDao() }
    singleOf(::SettingsRepository)
    single { TaskRepository(get(), get()) }
    single { get<DaytraceDatabase>().eventDao() }
    single { EventRepository(get(), get()) }
}

private val viewModelModule = module {
    viewModelOf(::AppViewModel)
    viewModelOf(::SettingsViewModel)
    viewModelOf(::TasksViewModel)
    viewModelOf(::TodayViewModel)
}

fun initKoin(config: KoinAppDeclaration? = null) {
    startKoin {
        config?.invoke(this)
        modules(platformModule, coreModule, dataModule, viewModelModule)
    }
}
