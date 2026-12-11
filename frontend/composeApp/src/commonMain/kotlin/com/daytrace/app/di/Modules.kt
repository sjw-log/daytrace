package com.daytrace.app.di

import com.daytrace.app.AppViewModel
import com.daytrace.app.ApplicationScope
import com.daytrace.app.data.event.EventRepository
import com.daytrace.app.data.local.DaytraceDatabase
import com.daytrace.app.data.note.NoteRepository
import com.daytrace.app.data.settings.SettingsRepository
import com.daytrace.app.data.task.TaskRepository
import com.daytrace.app.domain.time.CurrentDateProvider
import com.daytrace.app.ui.calendar.CalendarViewModel
import com.daytrace.app.ui.notes.NoteEditorArgs
import com.daytrace.app.ui.notes.NoteEditorViewModel
import com.daytrace.app.ui.notes.NotesViewModel
import com.daytrace.app.ui.quickadd.QuickAddViewModel
import com.daytrace.app.ui.settings.SettingsViewModel
import com.daytrace.app.ui.tasks.TasksViewModel
import com.daytrace.app.ui.today.TodayViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.datetime.Clock
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.KoinAppDeclaration
import org.koin.dsl.module

/** Provides `DaytraceDatabase`, `DataStore<Preferences>` and other platform pieces. */
expect val platformModule: Module

private val coreModule = module {
    single<Clock> { Clock.System }
    single { CurrentDateProvider(get()) }
    single { ApplicationScope(CoroutineScope(SupervisorJob() + Dispatchers.Default)) }
}

private val dataModule = module {
    single { get<DaytraceDatabase>().taskDao() }
    singleOf(::SettingsRepository)
    single { TaskRepository(get(), get()) }
    single { get<DaytraceDatabase>().eventDao() }
    single { EventRepository(get(), get()) }
    single { get<DaytraceDatabase>().noteDao() }
    single { NoteRepository(get(), get()) }
}

private val viewModelModule = module {
    viewModelOf(::AppViewModel)
    viewModelOf(::SettingsViewModel)
    viewModelOf(::TasksViewModel)
    viewModelOf(::TodayViewModel)
    viewModelOf(::CalendarViewModel)
    viewModelOf(::NotesViewModel)
    viewModelOf(::QuickAddViewModel)
    viewModel { (args: NoteEditorArgs) -> NoteEditorViewModel(args, get(), get(), get()) }
}

fun initKoin(config: KoinAppDeclaration? = null) {
    startKoin {
        config?.invoke(this)
        modules(platformModule, coreModule, dataModule, viewModelModule)
    }
}
