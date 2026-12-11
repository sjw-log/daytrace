package com.daytrace.app.data.local

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Before
import org.junit.Rule
import java.io.File
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Users already have data in older schemas; each version bump must keep it. */
@RunWith(AndroidJUnit4::class)
class MigrationTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val databaseFile = instrumentation.targetContext.getDatabasePath("migration-test.db")

    @get:Rule
    val helper = MigrationTestHelper(
        instrumentation = instrumentation,
        file = databaseFile,
        driver = BundledSQLiteDriver(),
        databaseClass = DaytraceDatabase::class,
    )

    /** Each test builds its own old-version file; leftovers from a previous test would look like a downgrade. */
    @Before
    fun deleteLeftoverDatabase() {
        listOf("", "-wal", "-shm", "-journal").forEach { suffix -> File(databaseFile.path + suffix).delete() }
    }

    @Test
    fun migrate1To2KeepsTasksAndAddsEvents() {
        helper.createDatabase(1).use { connection ->
            connection.execSQL(
                """
                INSERT INTO tasks (id, title, priority, sortOrder, recurrenceType, createdAt, updatedAt, version, pendingSync)
                VALUES ('task-1', '운동', 'HIGH', 1024.0, 'NONE', 0, 0, 0, 1)
                """.trimIndent(),
            )
        }

        helper.runMigrationsAndValidate(2).use { connection ->
            assertEquals(listOf("운동"), connection.titles("SELECT title FROM tasks WHERE id = 'task-1'"))

            connection.execSQL(
                """
                INSERT INTO events (id, title, eventDate, startTime, recurrenceType, createdAt, updatedAt, version, pendingSync)
                VALUES ('event-1', '병원', '2026-12-02', '09:00', 'NONE', 0, 0, 0, 1)
                """.trimIndent(),
            )
            assertEquals(listOf("병원"), connection.titles("SELECT title FROM events"))
        }
    }

    @Test
    fun migrate2To3KeepsTasksAndEventsAndAddsNotes() {
        helper.createDatabase(2).use { connection ->
            connection.execSQL(
                """
                INSERT INTO tasks (id, title, priority, sortOrder, recurrenceType, createdAt, updatedAt, version, pendingSync)
                VALUES ('task-1', '운동', 'HIGH', 1024.0, 'NONE', 0, 0, 0, 1)
                """.trimIndent(),
            )
            connection.execSQL(
                """
                INSERT INTO events (id, title, eventDate, startTime, recurrenceType, createdAt, updatedAt, version, pendingSync)
                VALUES ('event-1', '병원', '2026-12-10', '09:00', 'NONE', 0, 0, 0, 1)
                """.trimIndent(),
            )
        }

        helper.runMigrationsAndValidate(3).use { connection ->
            assertEquals(listOf("운동"), connection.titles("SELECT title FROM tasks"))
            assertEquals(listOf("병원"), connection.titles("SELECT title FROM events"))

            connection.execSQL(
                """
                INSERT INTO notes (id, title, content, pinned, createdAt, updatedAt, version, pendingSync)
                VALUES ('note-1', '장보기', '', 0, 0, 0, 0, 1)
                """.trimIndent(),
            )
            connection.execSQL(
                """
                INSERT INTO note_checklist_items (id, noteId, text, checked, sortOrder, createdAt, updatedAt, version, pendingSync)
                VALUES ('item-1', 'note-1', '우유', 0, 0.0, 0, 0, 0, 1)
                """.trimIndent(),
            )
            assertEquals(listOf("우유"), connection.titles("SELECT text FROM note_checklist_items"))
        }
    }

    @Test
    fun migrate3To4KeepsDataAndAddsTaskCompletions() {
        helper.createDatabase(3).use { connection ->
            connection.execSQL(
                """
                INSERT INTO tasks (id, title, dueDate, priority, sortOrder, recurrenceType, createdAt, updatedAt, version, pendingSync)
                VALUES ('task-1', '스트레칭', '2026-12-11', 'MEDIUM', 1024.0, 'DAILY', 0, 0, 0, 1)
                """.trimIndent(),
            )
            connection.execSQL(
                """
                INSERT INTO notes (id, title, content, pinned, createdAt, updatedAt, version, pendingSync)
                VALUES ('note-1', '장보기', '', 0, 0, 0, 0, 1)
                """.trimIndent(),
            )
        }

        helper.runMigrationsAndValidate(4).use { connection ->
            assertEquals(listOf("스트레칭"), connection.titles("SELECT title FROM tasks"))
            assertEquals(listOf("장보기"), connection.titles("SELECT title FROM notes"))

            connection.execSQL(
                """
                INSERT INTO task_completions (id, taskId, occurrenceDate, completedAt, createdAt, updatedAt, version, pendingSync)
                VALUES ('c-1', 'task-1', '2026-12-11', 0, 0, 0, 0, 1)
                """.trimIndent(),
            )
            assertEquals(listOf("2026-12-11"), connection.titles("SELECT occurrenceDate FROM task_completions"))
        }
    }

    @Test
    fun migrate1To3InOneGo() {
        helper.createDatabase(1).close()
        helper.runMigrationsAndValidate(3).use { connection ->
            assertTrue(connection.titles("SELECT title FROM notes").isEmpty())
        }
    }

    @Test
    fun emptyDatabaseMigratesTo2() {
        helper.createDatabase(1).close()
        helper.runMigrationsAndValidate(2).use { connection ->
            assertTrue(connection.titles("SELECT title FROM events").isEmpty())
        }
    }

    private fun SQLiteConnection.titles(sql: String): List<String> = prepare(sql).use { statement ->
        buildList { while (statement.step()) add(statement.getText(0)) }
    }
}
