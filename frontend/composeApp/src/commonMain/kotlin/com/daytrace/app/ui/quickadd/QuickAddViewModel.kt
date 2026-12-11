package com.daytrace.app.ui.quickadd

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.daytrace.app.data.event.EventRepository
import com.daytrace.app.data.note.NoteRepository
import com.daytrace.app.data.note.NoteSaveResult
import com.daytrace.app.data.task.TaskRepository
import com.daytrace.app.domain.event.EventValidationError
import com.daytrace.app.domain.event.defaultEventStartTime
import com.daytrace.app.domain.event.validateEventInput
import com.daytrace.app.domain.model.EventInput
import com.daytrace.app.domain.model.TaskInput
import com.daytrace.app.domain.task.TaskValidationError
import com.daytrace.app.domain.task.validateTaskInput
import com.daytrace.app.domain.time.CurrentDateProvider
import com.daytrace.app.ui.formatShortDate
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

sealed interface QuickAddResult {
    /** Saved; [message] is a short confirmation such as "Inbox에 추가했어요". */
    data class Saved(val message: String) : QuickAddResult
    data class Invalid(val errors: Set<QuickAddError>) : QuickAddResult
}

/** Shared save logic behind the `+` button on every tab. Holds no UI state: the sheet owns its [QuickAddForm]. */
class QuickAddViewModel(
    private val taskRepository: TaskRepository,
    private val eventRepository: EventRepository,
    private val noteRepository: NoteRepository,
    private val currentDateProvider: CurrentDateProvider,
) : ViewModel() {

    fun today(): LocalDate = currentDateProvider.today()

    fun defaultEventTime(): LocalTime = defaultEventStartTime(currentDateProvider.now())

    fun newForm(defaults: QuickAddDefaults): QuickAddForm =
        QuickAddForm(type = QuickAddType.TASK, date = defaults.date)
            .withType(defaults.type, today(), defaultEventTime())

    fun save(form: QuickAddForm): QuickAddResult {
        val errors = validate(form)
        if (errors.isNotEmpty()) return QuickAddResult.Invalid(errors)
        viewModelScope.launch {
            when (form.type) {
                QuickAddType.TASK -> taskRepository.addTask(form.toTaskInput())
                QuickAddType.EVENT -> eventRepository.addEvent(form.toEventInput())
                QuickAddType.NOTE -> noteRepository.save(null, form.toNoteDraft())
            }
        }
        return QuickAddResult.Saved(confirmation(form))
    }

    /** "자세히" for a note: saves what was typed (if anything) and reports the id so the editor can open it. */
    fun saveNoteForEditing(form: QuickAddForm, onReady: (noteId: String?) -> Unit) {
        viewModelScope.launch {
            val result = noteRepository.save(null, form.toNoteDraft())
            onReady((result as? NoteSaveResult.Saved)?.noteId)
        }
    }

    /** Saves from the full editors opened via "자세히". */
    fun saveTask(input: TaskInput): Set<TaskValidationError> {
        val errors = validateTaskInput(input)
        if (errors.isEmpty()) viewModelScope.launch { taskRepository.addTask(input) }
        return errors
    }

    fun saveEvent(input: EventInput): Set<EventValidationError> {
        val errors = validateEventInput(input)
        if (errors.isEmpty()) viewModelScope.launch { eventRepository.addEvent(input) }
        return errors
    }

    private fun validate(form: QuickAddForm): Set<QuickAddError> = when (form.type) {
        QuickAddType.TASK -> validateTaskInput(form.toTaskInput()).mapNotNull { error ->
            when (error) {
                TaskValidationError.BLANK_TITLE -> QuickAddError.BLANK_TITLE
                else -> null // Quick add only sets a start time, and only with a date.
            }
        }.toSet()
        QuickAddType.EVENT -> validateEventInput(form.toEventInput()).map { error ->
            when (error) {
                EventValidationError.BLANK_TITLE -> QuickAddError.BLANK_TITLE
                EventValidationError.MISSING_DATE -> QuickAddError.MISSING_DATE
                EventValidationError.MISSING_START_TIME -> QuickAddError.MISSING_TIME
                EventValidationError.END_NOT_AFTER_START -> QuickAddError.END_NOT_AFTER_START
                EventValidationError.INVALID_REPEAT_INTERVAL -> null // Quick add has no repeat option yet (Phase 3-4).
            }
        }.filterNotNull().toSet()
        QuickAddType.NOTE -> if (form.title.isBlank()) setOf(QuickAddError.BLANK_TITLE) else emptySet()
    }

    private fun confirmation(form: QuickAddForm): String {
        val today = today()
        val dateLabel = form.date?.let { formatShortDate(it, today) }
        return when (form.type) {
            QuickAddType.TASK -> when (form.date) {
                null -> "Inbox에 추가했어요"
                today -> "오늘 할 일에 추가했어요"
                else -> "$dateLabel 할 일로 추가했어요"
            }
            QuickAddType.EVENT -> "$dateLabel 일정을 추가했어요"
            QuickAddType.NOTE -> "메모를 추가했어요"
        }
    }
}
