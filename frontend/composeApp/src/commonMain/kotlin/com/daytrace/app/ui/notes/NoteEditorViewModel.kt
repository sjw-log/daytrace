package com.daytrace.app.ui.notes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.daytrace.app.ApplicationScope
import com.daytrace.app.data.note.NoteRepository
import com.daytrace.app.data.note.NoteSaveResult
import com.daytrace.app.domain.model.ChecklistItem
import com.daytrace.app.domain.model.NoteDraft
import com.daytrace.app.domain.model.toDraft
import com.daytrace.app.domain.note.isEmpty
import com.daytrace.app.domain.time.CurrentDateProvider
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.LocalDate
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.uuid.Uuid

/** Koin parameter wrapper: a nullable id cannot be passed to `parametersOf` directly. */
data class NoteEditorArgs(val noteId: String?)

data class NoteEditorUiState(
    val isLoading: Boolean = true,
    val draft: NoteDraft = NoteDraft(),
    val today: LocalDate? = null,
    /** Checklist line that should take keyboard focus (just added). */
    val focusItemId: String? = null,
)

/**
 * Autosaving note editor (PLAN.md D30): saves shortly after typing pauses and once more when the
 * screen closes, on [ApplicationScope] so leaving the screen cannot cancel it.
 */
@OptIn(FlowPreview::class)
class NoteEditorViewModel(
    args: NoteEditorArgs,
    private val noteRepository: NoteRepository,
    currentDateProvider: CurrentDateProvider,
    private val applicationScope: ApplicationScope,
    private val newItemId: () -> String = { Uuid.random().toString() },
    autosaveDelay: Duration = 700.milliseconds,
) : ViewModel() {

    private var noteId: String? = args.noteId
    private var lastSaved: NoteDraft? = null
    private var deleted = false
    private val saveMutex = Mutex()

    /** Counts edits. A StateFlow keeps its latest value, so an edit made before the autosave collector starts is not lost. */
    private val editCount = MutableStateFlow(0)

    private val state = MutableStateFlow(
        NoteEditorUiState(isLoading = args.noteId != null, today = currentDateProvider.today()),
    )
    val uiState: StateFlow<NoteEditorUiState> = state.asStateFlow()

    init {
        args.noteId?.let { id ->
            viewModelScope.launch {
                val note = noteRepository.getNote(id)
                if (note == null) noteId = null else lastSaved = note.toDraft()
                state.update { it.copy(isLoading = false, draft = note?.toDraft() ?: NoteDraft()) }
            }
        }
        viewModelScope.launch {
            editCount.filter { it > 0 }.debounce(autosaveDelay).collect { saveNow() }
        }
    }

    fun updateTitle(title: String) = edit { it.copy(title = title) }

    fun updateContent(content: String) = edit { it.copy(content = content) }

    fun setPinned(pinned: Boolean) = edit { it.copy(pinned = pinned) }

    fun setLinkedDate(date: LocalDate?) = edit { it.copy(linkedDate = date) }

    /** Adds an empty line after [afterItemId] (or at the end) and asks the UI to focus it. */
    fun addChecklistItem(afterItemId: String? = null) {
        val item = ChecklistItem(id = newItemId(), text = "")
        edit { draft ->
            val index = draft.checklist.indexOfFirst { it.id == afterItemId }
            val items = draft.checklist.toMutableList()
            if (index >= 0) items.add(index + 1, item) else items.add(item)
            draft.copy(checklist = items)
        }
        state.update { it.copy(focusItemId = item.id) }
    }

    fun updateChecklistText(itemId: String, text: String) = editItem(itemId) { it.copy(text = text) }

    fun toggleChecklistItem(itemId: String) = editItem(itemId) { it.copy(checked = !it.checked) }

    fun removeChecklistItem(itemId: String) = edit { draft ->
        draft.copy(checklist = draft.checklist.filterNot { it.id == itemId })
    }

    fun focusHandled() {
        state.update { it.copy(focusItemId = null) }
    }

    /** Deletes the note (if it was ever saved) and reports its id, or null for a never-saved note. */
    fun delete(onDeleted: (deletedNoteId: String?) -> Unit) {
        viewModelScope.launch {
            val id = saveMutex.withLock {
                deleted = true
                noteId?.also { noteRepository.delete(it) }
            }
            onDeleted(id)
        }
    }

    /** Writes the draft if it changed since the last save. Returns null when nothing was written. */
    internal suspend fun saveNow(): NoteSaveResult? = saveMutex.withLock {
        val draft = state.value.draft
        if (deleted || state.value.isLoading || draft == lastSaved) return@withLock null
        if (lastSaved == null && noteId == null && draft.isEmpty()) return@withLock null

        noteRepository.save(noteId, draft).also { result ->
            when (result) {
                is NoteSaveResult.Saved -> {
                    noteId = result.noteId
                    lastSaved = draft
                }
                NoteSaveResult.Deleted -> {
                    noteId = null
                    lastSaved = null
                }
                NoteSaveResult.Discarded -> Unit
            }
        }
    }

    override fun onCleared() {
        applicationScope.launch { saveNow() }
    }

    private fun edit(change: (NoteDraft) -> NoteDraft) {
        state.update { it.copy(draft = change(it.draft)) }
        editCount.update { it + 1 }
    }

    private fun editItem(itemId: String, change: (ChecklistItem) -> ChecklistItem) = edit { draft ->
        draft.copy(checklist = draft.checklist.map { if (it.id == itemId) change(it) else it })
    }
}
