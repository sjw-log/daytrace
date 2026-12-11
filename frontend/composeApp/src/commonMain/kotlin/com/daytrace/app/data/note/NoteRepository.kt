package com.daytrace.app.data.note

import com.daytrace.app.data.local.note.NoteChecklistItemEntity
import com.daytrace.app.data.local.note.NoteDao
import com.daytrace.app.data.local.note.NoteEntity
import com.daytrace.app.data.local.note.NoteWithItems
import com.daytrace.app.domain.model.ChecklistItem
import com.daytrace.app.domain.model.Note
import com.daytrace.app.domain.model.NoteDraft
import com.daytrace.app.domain.note.isEmpty
import com.daytrace.app.domain.note.withoutBlankChecklistItems
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.Clock
import kotlin.uuid.Uuid

sealed interface NoteSaveResult {
    data class Saved(val noteId: String) : NoteSaveResult

    /** A new note that was still empty: nothing was written. */
    data object Discarded : NoteSaveResult

    /** An existing note that was emptied: it was (soft) deleted. */
    data object Deleted : NoteSaveResult
}

/** Local source of truth for notes and their checklists. Same sync bookkeeping as the other repositories. */
class NoteRepository(
    private val noteDao: NoteDao,
    private val clock: Clock,
    private val newId: () -> String = { Uuid.random().toString() },
) {
    fun observeNotes(): Flow<List<Note>> =
        noteDao.observeActive().map { notes -> notes.map { it.toNote() } }

    suspend fun getNote(id: String): Note? =
        noteDao.findById(id)?.takeIf { it.note.deletedAt == null }?.toNote()

    /**
     * Creates or updates a note from the editor's draft. Checklist lines removed in the editor
     * are soft-deleted so the removal syncs too.
     */
    suspend fun save(noteId: String?, draft: NoteDraft): NoteSaveResult {
        val cleaned = draft.withoutBlankChecklistItems()
        val existing = noteId?.let { noteDao.findById(it) }?.takeIf { it.note.deletedAt == null }

        if (cleaned.isEmpty()) {
            if (existing == null) return NoteSaveResult.Discarded
            delete(existing.note.id)
            return NoteSaveResult.Deleted
        }

        val now = clock.now()
        val id = existing?.note?.id ?: noteId ?: newId()
        val note = existing?.note?.copy(
            title = cleaned.title,
            content = cleaned.content,
            linkedDate = cleaned.linkedDate,
            pinned = cleaned.pinned,
            updatedAt = now,
            pendingSync = true,
        ) ?: NoteEntity(
            id = id,
            title = cleaned.title,
            content = cleaned.content,
            linkedDate = cleaned.linkedDate,
            pinned = cleaned.pinned,
            createdAt = now,
            updatedAt = now,
        )

        val existingItems = existing?.items.orEmpty().associateBy { it.id }
        val keptIds = cleaned.checklist.map { it.id }.toSet()
        val savedItems = cleaned.checklist.mapIndexed { index, item ->
            existingItems[item.id]?.copy(
                text = item.text,
                checked = item.checked,
                sortOrder = index.toDouble(),
                updatedAt = now,
                deletedAt = null,
                pendingSync = true,
            ) ?: NoteChecklistItemEntity(
                id = item.id,
                noteId = id,
                text = item.text,
                checked = item.checked,
                sortOrder = index.toDouble(),
                createdAt = now,
                updatedAt = now,
            )
        }
        val removedItems = existingItems.values
            .filter { it.id !in keptIds && it.deletedAt == null }
            .map { it.copy(deletedAt = now, updatedAt = now, pendingSync = true) }

        noteDao.saveNote(note, savedItems + removedItems)
        return NoteSaveResult.Saved(id)
    }

    suspend fun delete(id: String) {
        val note = noteDao.findById(id)?.note?.takeIf { it.deletedAt == null } ?: return
        val now = clock.now()
        noteDao.upsertNote(note.copy(deletedAt = now, updatedAt = now, pendingSync = true))
    }

    suspend fun restore(id: String) {
        val note = noteDao.findById(id)?.note?.takeIf { it.deletedAt != null } ?: return
        noteDao.upsertNote(note.copy(deletedAt = null, updatedAt = clock.now(), pendingSync = true))
    }
}

internal fun NoteWithItems.toNote() = Note(
    id = note.id,
    title = note.title,
    content = note.content,
    linkedDate = note.linkedDate,
    pinned = note.pinned,
    checklist = items
        .filter { it.deletedAt == null }
        .sortedBy { it.sortOrder }
        .map { ChecklistItem(id = it.id, text = it.text, checked = it.checked) },
    updatedAt = note.updatedAt,
)
