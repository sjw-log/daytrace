package com.daytrace.app.domain.task

import com.daytrace.app.domain.model.TaskInput

enum class TaskValidationError {
    BLANK_TITLE,
    TIME_WITHOUT_DATE,
    END_WITHOUT_START,
    END_NOT_AFTER_START,
}

/** Rules from PLAN.md §1.4 and docs/DB_SCHEMA.md `tasks`. Empty result = valid. */
fun validateTaskInput(input: TaskInput): Set<TaskValidationError> = buildSet {
    if (input.title.isBlank()) add(TaskValidationError.BLANK_TITLE)
    if (input.dueDate == null && (input.startTime != null || input.endTime != null)) {
        add(TaskValidationError.TIME_WITHOUT_DATE)
    }
    if (input.endTime != null) {
        when {
            input.startTime == null -> add(TaskValidationError.END_WITHOUT_START)
            input.endTime <= input.startTime -> add(TaskValidationError.END_NOT_AFTER_START)
        }
    }
}
