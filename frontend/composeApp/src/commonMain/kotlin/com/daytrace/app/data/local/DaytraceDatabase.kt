package com.daytrace.app.data.local

import androidx.room.AutoMigration
import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.room.TypeConverters
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.daytrace.app.data.local.event.EventDao
import com.daytrace.app.data.local.event.EventEntity
import com.daytrace.app.data.local.task.TaskDao
import com.daytrace.app.data.local.task.TaskEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO

internal const val DATABASE_FILE_NAME = "daytrace.db"

/**
 * Schema history (exported to `composeApp/schemas/`):
 * 1 — tasks
 * 2 — + events (auto-migration, existing data kept)
 */
@Database(
    entities = [TaskEntity::class, EventEntity::class],
    version = 2,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
)
@TypeConverters(Converters::class)
@ConstructedBy(DaytraceDatabaseConstructor::class)
abstract class DaytraceDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun eventDao(): EventDao
}

// Room's KSP processor generates the `actual` implementations.
@Suppress("NO_ACTUAL_FOR_EXPECT")
expect object DaytraceDatabaseConstructor : RoomDatabaseConstructor<DaytraceDatabase> {
    override fun initialize(): DaytraceDatabase
}

/** Platforms provide the builder (file location); driver and threading are shared. */
fun buildDaytraceDatabase(builder: RoomDatabase.Builder<DaytraceDatabase>): DaytraceDatabase =
    builder
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()
