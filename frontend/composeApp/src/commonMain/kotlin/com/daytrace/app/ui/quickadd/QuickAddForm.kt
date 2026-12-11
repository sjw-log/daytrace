package com.daytrace.app.ui.quickadd

import com.daytrace.app.domain.model.EventInput
import com.daytrace.app.domain.model.NoteDraft
import com.daytrace.app.domain.model.Priority
import com.daytrace.app.domain.model.TaskInput
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

enum class QuickAddType { TASK, EVENT, NOTE }

/** What each tab pre-selects when its `+` is pressed (PLAN.md §1.3, Phase 2-4 plan). */
data class QuickAddDefaults(val type: QuickAddType, val date: LocalDate?)

enum class QuickAddError { BLANK_TITLE, MISSING_DATE, MISSING_TIME, END_NOT_AFTER_START }

/**
 * The quick-add sheet's state. One form serves all three types so switching type keeps what was typed.
 * Phase 3 fills these fields from natural-language input ("내일 3시 운동").
 */
data class QuickAddForm(
    val type: QuickAddType,
    val title: String = "",
    val date: LocalDate? = null,
    val time: LocalTime? = null,
    val priority: Priority = Priority.MEDIUM,
) {
    /** Events need a date and a time, so switching to one fills them in; other fields are kept. */
    fun withType(newType: QuickAddType, today: LocalDate, defaultEventTime: LocalTime): QuickAddForm =
        if (newType == QuickAddType.EVENT) {
            copy(type = newType, date = date ?: today, time = time ?: defaultEventTime)
        } else {
            copy(type = newType)
        }

    /** A task's time only counts when it has a date (PLAN.md §1.4). */
    fun withDate(newDate: LocalDate?): QuickAddForm =
        if (newDate == null && type != QuickAddType.EVENT) copy(date = null, time = null) else copy(date = newDate)

    fun toTaskInput() = TaskInput(
        title = title,
        dueDate = date,
        startTime = time.takeIf { date != null },
        priority = priority,
    )

    fun toEventInput() = EventInput(title = title, eventDate = date, startTime = time)

    fun toNoteDraft() = NoteDraft(title = title.trim(), linkedDate = date)
}
