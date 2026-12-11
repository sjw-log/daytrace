package com.daytrace.app.data.local.note

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
abstract class NoteDao {
    @Transaction
    @Query("SELECT * FROM notes WHERE deletedAt IS NULL")
    abstract fun observeActive(): Flow<List<NoteWithItems>>

    /** Includes soft-deleted notes so a deletion can be undone. */
    @Transaction
    @Query("SELECT * FROM notes WHERE id = :id")
    abstract suspend fun findById(id: String): NoteWithItems?

    @Upsert
    abstract suspend fun upsertNote(note: NoteEntity)

    @Upsert
    abstract suspend fun upsertItems(items: List<NoteChecklistItemEntity>)

    /** A note and its checklist are written together so a half-saved note is never visible. */
    @Transaction
    open suspend fun saveNote(note: NoteEntity, items: List<NoteChecklistItemEntity>) {
        upsertNote(note)
        if (items.isNotEmpty()) upsertItems(items)
    }
}
