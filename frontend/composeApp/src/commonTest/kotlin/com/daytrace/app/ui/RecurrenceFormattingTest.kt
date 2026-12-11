package com.daytrace.app.ui

import com.daytrace.app.domain.model.Recurrence
import com.daytrace.app.domain.model.RecurrenceType
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class RecurrenceFormattingTest {
    private val friday = LocalDate(2026, 12, 11)

    @Test
    fun labelsNameTheDay() {
        assertEquals("매일", formatRecurrence(Recurrence(RecurrenceType.DAILY), friday))
        assertEquals("매주 금요일", formatRecurrence(Recurrence(RecurrenceType.WEEKLY), friday))
        assertEquals("매월 11일", formatRecurrence(Recurrence(RecurrenceType.MONTHLY), friday))
        assertEquals("3일마다", formatRecurrence(Recurrence(RecurrenceType.EVERY_N_DAYS, 3), friday))
        assertEquals("반복 안 함", formatRecurrence(Recurrence.NONE, friday))
    }
}
