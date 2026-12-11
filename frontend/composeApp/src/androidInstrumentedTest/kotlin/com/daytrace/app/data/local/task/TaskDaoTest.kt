package com.daytrace.app.data.local.task

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.daytrace.app.data.local.DaytraceDatabase
import com.daytrace.app.domain.model.Priority
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Runs the real Room SQL on a device/emulator: `./gradlew :composeApp:connectedDebugAndroidTest`. */
@RunWith(AndroidJUnit4::class)
class TaskDaoTest {
    private lateinit var database: DaytraceDatabase
    private lateinit var dao: TaskDao
    private val now = Instant.parse("2026-12-01T00:00:00Z")

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder<DaytraceDatabase>(context)
            .setDriver(BundledSQLiteDriver())
            .build()
        dao = database.taskDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun entity(id: String, sortOrder: Double, deletedAt: Instant? = null) = TaskEntity(
        id = id,
        title = "task $id",
        dueDate = LocalDate(2026, 12, 1),
        startTime = LocalTime(14, 30),
        priority = Priority.HIGH,
        sortOrder = sortOrder,
        createdAt = now,
        updatedAt = now,
        deletedAt = deletedAt,
    )

    @Test
    fun observeActiveSkipsDeletedAndOrdersBySortOrder() = runTest {
        dao.upsert(entity("b", sortOrder = 2.0))
        dao.upsert(entity("a", sortOrder = 1.0))
        dao.upsert(entity("gone", sortOrder = 0.5, deletedAt = now))

        assertEquals(listOf("a", "b"), dao.observeActive().first().map { it.id })
    }

    @Test
    fun datesTimesAndEnumsRoundTrip() = runTest {
        dao.upsert(entity("a", sortOrder = 1.0))

        val loaded = dao.findById("a")!!
        assertEquals(LocalDate(2026, 12, 1), loaded.dueDate)
        assertEquals(LocalTime(14, 30), loaded.startTime)
        assertEquals(Priority.HIGH, loaded.priority)
        assertEquals(now, loaded.createdAt)
    }

    @Test
    fun findByIdReturnsDeletedRowsForUndo() = runTest {
        dao.upsert(entity("gone", sortOrder = 1.0, deletedAt = now))
        assertEquals(now, dao.findById("gone")!!.deletedAt)
    }

    @Test
    fun completionsAreUniquePerTaskAndDateAndDeletedOnesAreHidden() = runTest {
        dao.upsert(entity("a", sortOrder = 1.0))
        val date = LocalDate(2026, 12, 11)
        val completion = TaskCompletionEntity(
            id = "c1",
            taskId = "a",
            occurrenceDate = date,
            completedAt = now,
            createdAt = now,
            updatedAt = now,
        )
        dao.upsertCompletion(completion)
        assertEquals(listOf("c1"), dao.observeCompletions().first().map { it.id })
        assertEquals("c1", dao.findCompletion("a", date)!!.id)

        dao.upsertCompletion(completion.copy(deletedAt = now))
        assertTrue(dao.observeCompletions().first().isEmpty())
        assertEquals(now, dao.findCompletion("a", date)!!.deletedAt, "kept as a tombstone for sync")
    }

    @Test
    fun maxSortOrderIgnoresDeletedRows() = runTest {
        assertNull(dao.maxSortOrder())
        dao.upsert(entity("a", sortOrder = 1.0))
        dao.upsert(entity("gone", sortOrder = 9.0, deletedAt = now))
        assertEquals(1.0, dao.maxSortOrder())
    }
}
