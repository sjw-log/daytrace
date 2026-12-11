package com.daytrace.app.data.local.note

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate

/** Mirrors `notes` in docs/DB_SCHEMA.md, plus the local-only `pendingSync` flag. */
@Entity(tableName = "notes", indices = [Index("linkedDate")])
data class NoteEntity(
    @PrimaryKey val id: String,
    val title: String,
    val content: String,
    val linkedDate: LocalDate? = null,
    val pinned: Boolean = false,
    val createdAt: Instant,
    val updatedAt: Instant,
    val deletedAt: Instant? = null,
    val version: Long = 0,
    val pendingSync: Boolean = true,
)

/** Mirrors `note_checklist_items`. Synced on its own, so it carries the same bookkeeping columns. */
@Entity(
    tableName = "note_checklist_items",
    foreignKeys = [
        ForeignKey(
            entity = NoteEntity::class,
            parentColumns = ["id"],
            childColumns = ["noteId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("noteId")],
)
data class NoteChecklistItemEntity(
    @PrimaryKey val id: String,
    val noteId: String,
    val text: String,
    val checked: Boolean,
    val sortOrder: Double,
    val createdAt: Instant,
    val updatedAt: Instant,
    val deletedAt: Instant? = null,
    val version: Long = 0,
    val pendingSync: Boolean = true,
)

/** A note with all of its checklist rows, including soft-deleted ones (filtered when mapping). */
data class NoteWithItems(
    @Embedded val note: NoteEntity,
    @Relation(parentColumn = "id", entityColumn = "noteId")
    val items: List<NoteChecklistItemEntity>,
)
