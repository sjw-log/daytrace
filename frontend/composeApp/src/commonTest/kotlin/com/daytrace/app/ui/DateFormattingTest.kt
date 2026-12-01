package com.daytrace.app.ui

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class DateFormattingTest {
    @Test
    fun formatsMonthDayAndWeekdayInKorean() {
        assertEquals("12월 1일 화요일", formatKoreanDate(LocalDate(2026, 12, 1)))
    }

    @Test
    fun formatsSundayAtWeekStart() {
        assertEquals("12월 6일 일요일", formatKoreanDate(LocalDate(2026, 12, 6)))
    }
}
