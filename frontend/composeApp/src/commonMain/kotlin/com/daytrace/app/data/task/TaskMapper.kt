package com.daytrace.app.data.task

import com.daytrace.app.data.local.task.TaskCompletionEntity
import com.daytrace.app.data.local.task.TaskEntity
import com.daytrace.app.domain.model.Recurrence
import com.daytrace.app.domain.model.Task

internal fun TaskEntity.toTask(completions: List<TaskCompletionEntity> = emptyList()) = Task(
    id = id,
    title = title,
    memo = memo,
    dueDate = dueDate,
    startTime = startTime,
    endTime = endTime,
    priority = priority,
    sortOrder = sortOrder,
    completedAt = completedAt,
    createdAt = createdAt,
    recurrence = Recurrence(recurrenceType, recurrenceInterval),
    seriesStartDate = dueDate,
    occurrenceCompletions = completions.associate { it.occurrenceDate to it.completedAt },
)
