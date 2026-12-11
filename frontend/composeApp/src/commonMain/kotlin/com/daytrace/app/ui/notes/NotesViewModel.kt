package com.daytrace.app.ui.notes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.daytrace.app.data.note.NoteRepository
import com.daytrace.app.domain.model.Note
import com.daytrace.app.domain.note.searchNotes
import com.daytrace.app.domain.note.sortNotes
import com.daytrace.app.domain.time.CurrentDateProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

data class NotesUiState(
    val isLoading: Boolean = true,
    val query: String = "",
    val today: LocalDate? = null,
    val notes: List<Note> = emptyList(),
    val hasAnyNotes: Boolean = false,
)

class NotesViewModel(
    private val noteRepository: NoteRepository,
    currentDateProvider: CurrentDateProvider,
) : ViewModel() {

    private val query = MutableStateFlow("")

    val uiState: StateFlow<NotesUiState> = combine(
        noteRepository.observeNotes(),
        query,
        currentDateProvider.currentDate,
    ) { notes, query, today ->
        NotesUiState(
            isLoading = false,
            query = query,
            today = today,
            notes = searchNotes(sortNotes(notes), query),
            hasAnyNotes = notes.isNotEmpty(),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NotesUiState())

    fun updateQuery(newQuery: String) {
        query.value = newQuery
    }

    fun restore(noteId: String) {
        viewModelScope.launch { noteRepository.restore(noteId) }
    }
}
