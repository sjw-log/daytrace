package com.daytrace.app.data.local

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.room.TypeConverters
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.daytrace.app.data.local.task.TaskDao
import com.daytrace.app.data.local.task.TaskEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO

internal const val DATABASE_FILE_NAME = "daytrace.db"

@Database(entities = [TaskEntity::class], version = 1)
@TypeConverters(Converters::class)
@ConstructedBy(DaytraceDatabaseConstructor::class)
abstract class DaytraceDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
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
