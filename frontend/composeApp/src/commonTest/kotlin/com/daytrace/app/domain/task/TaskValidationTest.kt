package com.daytrace.app.domain.task

import com.daytrace.app.domain.model.TaskInput
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TaskValidationTest {
    private val date = LocalDate(2026, 12, 1)

    @Test
    fun titleOnlyIsValid() {
        assertTrue(validateTaskInput(TaskInput(title = "책 읽기")).isEmpty())
    }

    @Test
    fun dateTimeRangeIsValid() {
        val input = TaskInput("운동", dueDate = date, startTime = LocalTime(14, 0), endTime = LocalTime(15, 0))
        assertTrue(validateTaskInput(input).isEmpty())
    }

    @Test
    fun blankTitleIsRejected() {
        assertEquals(setOf(TaskValidationError.BLANK_TITLE), validateTaskInput(TaskInput("   ")))
    }

    @Test
    fun timeWithoutDateIsRejected() {
        val errors = validateTaskInput(TaskInput("운동", startTime = LocalTime(14, 0)))
        assertEquals(setOf(TaskValidationError.TIME_WITHOUT_DATE), errors)
    }

    @Test
    fun endWithoutStartIsRejected() {
        val errors = validateTaskInput(TaskInput("운동", dueDate = date, endTime = LocalTime(15, 0)))
        assertEquals(setOf(TaskValidationError.END_WITHOUT_START), errors)
    }

    @Test
    fun endEqualToStartIsRejected() {
        val input = TaskInput("운동", dueDate = date, startTime = LocalTime(14, 0), endTime = LocalTime(14, 0))
        assertEquals(setOf(TaskValidationError.END_NOT_AFTER_START), validateTaskInput(input))
    }
}
