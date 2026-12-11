package com.daytrace.app.data.local.note

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.daytrace.app.data.local.DaytraceDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Real Room SQL on a device/emulator: `./gradlew :composeApp:connectedDebugAndroidTest`. */
@RunWith(AndroidJUnit4::class)
class NoteDaoTest {
    private lateinit var database: DaytraceDatabase
    private lateinit var dao: NoteDao
    private val now = Instant.parse("2026-12-10T00:00:00Z")

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder<DaytraceDatabase>(context)
            .setDriver(BundledSQLiteDriver())
            .build()
        dao = database.noteDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun note(id: String, deletedAt: Instant? = null) = NoteEntity(
        id = id,
        title = "note $id",
        content = "body",
        linkedDate = LocalDate(2026, 12, 10),
        pinned = true,
        createdAt = now,
        updatedAt = now,
        deletedAt = deletedAt,
    )

    private fun item(id: String, noteId: String, sortOrder: Double) = NoteChecklistItemEntity(
        id = id,
        noteId = noteId,
        text = "item $id",
        checked = false,
        sortOrder = sortOrder,
        createdAt = now,
        updatedAt = now,
    )

    @Test
    fun saveNoteStoresNoteWithItsChecklist() = runTest {
        dao.saveNote(note("n"), listOf(item("b", "n", 1.0), item("a", "n", 0.0)))

        val loaded = dao.findById("n")!!
        assertEquals(LocalDate(2026, 12, 10), loaded.note.linkedDate)
        assertTrue(loaded.note.pinned)
        assertEquals(setOf("a", "b"), loaded.items.map { it.id }.toSet())
    }

    @Test
    fun observeActiveSkipsDeletedNotes() = runTest {
        dao.saveNote(note("kept"), emptyList())
        dao.saveNote(note("gone", deletedAt = now), emptyList())

        assertEquals(listOf("kept"), dao.observeActive().first().map { it.note.id })
    }

    @Test
    fun findByIdReturnsDeletedNotesForUndo() = runTest {
        dao.saveNote(note("gone", deletedAt = now), emptyList())
        assertEquals(now, dao.findById("gone")!!.note.deletedAt)
    }
}
