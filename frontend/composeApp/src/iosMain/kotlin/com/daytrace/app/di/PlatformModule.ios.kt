package com.daytrace.app.di

import androidx.room.Room
import com.daytrace.app.data.local.DATABASE_FILE_NAME
import com.daytrace.app.data.local.DaytraceDatabase
import com.daytrace.app.data.local.buildDaytraceDatabase
import com.daytrace.app.data.settings.PREFERENCES_FILE_NAME
import com.daytrace.app.data.settings.createPreferencesDataStore
import kotlinx.cinterop.ExperimentalForeignApi
import org.koin.dsl.module
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

// Not compiled on Windows; verify on macOS (PLAN.md Phase 8).
actual val platformModule = module {
    single<DaytraceDatabase> {
        buildDaytraceDatabase(
            Room.databaseBuilder<DaytraceDatabase>(name = documentPath(DATABASE_FILE_NAME)),
        )
    }
    single { createPreferencesDataStore { documentPath(PREFERENCES_FILE_NAME) } }
}

@OptIn(ExperimentalForeignApi::class)
private fun documentPath(fileName: String): String {
    val documentDirectory = NSFileManager.defaultManager.URLForDirectory(
        directory = NSDocumentDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = false,
        error = null,
    )
    return requireNotNull(documentDirectory?.path) { "Documents directory is unavailable" } + "/$fileName"
}
