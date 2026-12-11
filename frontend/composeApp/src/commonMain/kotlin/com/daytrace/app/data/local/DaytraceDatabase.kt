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
import com.daytrace.app.data.local.note.NoteChecklistItemEntity
import com.daytrace.app.data.local.note.NoteDao
import com.daytrace.app.data.local.note.NoteEntity
import com.daytrace.app.data.local.task.TaskCompletionEntity
import com.daytrace.app.data.local.task.TaskDao
import com.daytrace.app.data.local.task.TaskEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO

internal const val DATABASE_FILE_NAME = "daytrace.db"

/**
 * Schema history (exported to `composeApp/schemas/`):
 * 1 — tasks
 * 2 — + events (auto-migration, existing data kept)
 * 3 — + notes, note_checklist_items (auto-migration)
 * 4 — + task_completions for repeating tasks (auto-migration)
 */
@Database(
    entities = [
        TaskEntity::class,
        TaskCompletionEntity::class,
        EventEntity::class,
        NoteEntity::class,
        NoteChecklistItemEntity::class,
    ],
    version = 4,
    autoMigrations = [
        AutoMigration(from = 1, to = 2),
        AutoMigration(from = 2, to = 3),
        AutoMigration(from = 3, to = 4),
    ],
)
@TypeConverters(Converters::class)
@ConstructedBy(DaytraceDatabaseConstructor::class)
abstract class DaytraceDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun eventDao(): EventDao
    abstract fun noteDao(): NoteDao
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
