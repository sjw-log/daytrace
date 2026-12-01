package com.daytrace.app.di

import androidx.room.Room
import com.daytrace.app.data.local.DATABASE_FILE_NAME
import com.daytrace.app.data.local.DaytraceDatabase
import com.daytrace.app.data.local.buildDaytraceDatabase
import com.daytrace.app.data.settings.PREFERENCES_FILE_NAME
import com.daytrace.app.data.settings.createPreferencesDataStore
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

actual val platformModule = module {
    single<DaytraceDatabase> {
        val context = androidContext()
        buildDaytraceDatabase(
            Room.databaseBuilder<DaytraceDatabase>(
                context = context,
                name = context.getDatabasePath(DATABASE_FILE_NAME).absolutePath,
            ),
        )
    }
    single {
        createPreferencesDataStore {
            androidContext().filesDir.resolve(PREFERENCES_FILE_NAME).absolutePath
        }
    }
}
