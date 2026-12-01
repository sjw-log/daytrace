package com.daytrace.app.data.task

import com.daytrace.app.data.local.task.TaskEntity
import com.daytrace.app.domain.model.Task

internal fun TaskEntity.toTask() = Task(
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
)
