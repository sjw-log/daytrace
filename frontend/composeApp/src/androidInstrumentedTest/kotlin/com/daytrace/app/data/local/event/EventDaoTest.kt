package com.daytrace.app.data.local.event

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.daytrace.app.data.local.DaytraceDatabase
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

/** Real Room SQL on a device/emulator: `./gradlew :composeApp:connectedDebugAndroidTest`. */
@RunWith(AndroidJUnit4::class)
class EventDaoTest {
    private lateinit var database: DaytraceDatabase
    private lateinit var dao: EventDao
    private val now = Instant.parse("2026-12-02T00:00:00Z")
    private val today = LocalDate(2026, 12, 2)

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder<DaytraceDatabase>(context)
            .setDriver(BundledSQLiteDriver())
            .build()
        dao = database.eventDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun entity(id: String, date: LocalDate, start: LocalTime, deletedAt: Instant? = null) = EventEntity(
        id = id,
        title = "event $id",
        eventDate = date,
        startTime = start,
        createdAt = now,
        updatedAt = now,
        deletedAt = deletedAt,
    )

    @Test
    fun observeOnDateFiltersByDateAndSortsByStartTime() = runTest {
        dao.upsert(entity("late", today, LocalTime(15, 0)))
        dao.upsert(entity("early", today, LocalTime(9, 5)))
        dao.upsert(entity("tomorrow", LocalDate(2026, 12, 3), LocalTime(8, 0)))
        dao.upsert(entity("gone", today, LocalTime(10, 0), deletedAt = now))

        assertEquals(listOf("early", "late"), dao.observeOnDate(today).first().map { it.id })
    }

    @Test
    fun findByIdReturnsDeletedRowsForUndo() = runTest {
        dao.upsert(entity("gone", today, LocalTime(10, 0), deletedAt = now))
        assertEquals(now, dao.findById("gone")!!.deletedAt)
    }
}
