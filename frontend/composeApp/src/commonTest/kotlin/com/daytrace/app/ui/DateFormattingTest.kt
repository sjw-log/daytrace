package com.daytrace.app.ui

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals

class DateFormattingTest {
    private val today = LocalDate(2026, 12, 1)

    @Test
    fun formatsMonthDayAndWeekdayInKorean() {
        assertEquals("12월 1일 화요일", formatKoreanDate(LocalDate(2026, 12, 1)))
    }

    @Test
    fun formatsSundayAtWeekStart() {
        assertEquals("12월 6일 일요일", formatKoreanDate(LocalDate(2026, 12, 6)))
    }

    @Test
    fun nearbyDaysAreRelative() {
        assertEquals("오늘", formatShortDate(today, today))
        assertEquals("내일", formatShortDate(LocalDate(2026, 12, 2), today))
        assertEquals("어제", formatShortDate(LocalDate(2026, 11, 30), today))
    }

    @Test
    fun otherDaysShowMonthDayAndWeekday() {
        assertEquals("12월 3일 (목)", formatShortDate(LocalDate(2026, 12, 3), today))
    }

    @Test
    fun timesArePaddedAndRangesJoined() {
        assertEquals("09:05", formatTime(LocalTime(9, 5)))
        assertEquals("14:00–15:30", formatTimeRange(LocalTime(14, 0), LocalTime(15, 30)))
        assertEquals("14:00", formatTimeRange(LocalTime(14, 0), null))
    }
}
