package com.daytrace.app.testing

import com.daytrace.app.data.local.note.NoteChecklistItemEntity
import com.daytrace.app.data.local.note.NoteDao
import com.daytrace.app.data.local.note.NoteEntity
import com.daytrace.app.data.local.note.NoteWithItems
import com.daytrace.app.domain.model.ChecklistItem
import com.daytrace.app.domain.model.Note
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate

fun note(
    id: String,
    title: String = "",
    content: String = "",
    linkedDate: LocalDate? = null,
    pinned: Boolean = false,
    checklist: List<ChecklistItem> = emptyList(),
    updatedAt: Instant = BASE_INSTANT,
) = Note(id, title, content, linkedDate, pinned, checklist, updatedAt)

/** In-memory NoteDao with the same visible behavior as the Room queries. */
class FakeNoteDao : NoteDao() {
    private val notes = MutableStateFlow<Map<String, NoteEntity>>(emptyMap())
    private val items = MutableStateFlow<Map<String, NoteChecklistItemEntity>>(emptyMap())

    val allItems: Collection<NoteChecklistItemEntity> get() = items.value.values

    private fun withItems(note: NoteEntity) =
        NoteWithItems(note, items.value.values.filter { it.noteId == note.id })

    override fun observeActive(): Flow<List<NoteWithItems>> = combine(notes, items) { noteMap, itemMap ->
        noteMap.values.filter { it.deletedAt == null }
            .map { note -> NoteWithItems(note, itemMap.values.filter { it.noteId == note.id }) }
    }

    override suspend fun findById(id: String): NoteWithItems? = notes.value[id]?.let(::withItems)

    override suspend fun upsertNote(note: NoteEntity) {
        notes.value = notes.value + (note.id to note)
    }

    override suspend fun upsertItems(items: List<NoteChecklistItemEntity>) {
        this.items.value = this.items.value + items.associateBy { it.id }
    }
}
