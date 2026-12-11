package com.daytrace.app.domain.recurrence

import com.daytrace.app.domain.model.Recurrence
import com.daytrace.app.domain.model.RecurrenceType
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RecurrenceRulesTest {
    private val daily = Recurrence(RecurrenceType.DAILY)
    private val weekly = Recurrence(RecurrenceType.WEEKLY)
    private val monthly = Recurrence(RecurrenceType.MONTHLY)
    private fun everyDays(n: Int) = Recurrence(RecurrenceType.EVERY_N_DAYS, n)

    private val friday = LocalDate(2026, 12, 11)

    @Test
    fun nothingOccursBeforeTheStart() {
        assertFalse(daily.occursOn(friday, LocalDate(2026, 12, 10)))
        assertTrue(daily.occursOn(friday, friday))
    }

    @Test
    fun weeklyRepeatsOnTheStartWeekday() {
        assertTrue(weekly.occursOn(friday, LocalDate(2026, 12, 18)))
        assertFalse(weekly.occursOn(friday, LocalDate(2026, 12, 17)))
    }

    @Test
    fun monthlyOnThe31stUsesTheLastDayOfShortMonths() {
        val start = LocalDate(2027, 1, 31)
        assertTrue(monthly.occursOn(start, LocalDate(2027, 2, 28)))
        assertTrue(monthly.occursOn(start, LocalDate(2027, 4, 30)))
        assertFalse(monthly.occursOn(start, LocalDate(2027, 4, 29)))
        assertTrue(monthly.occursOn(start, LocalDate(2028, 2, 29)), "leap year")
        assertFalse(monthly.occursOn(start, LocalDate(2028, 2, 28)))
    }

    @Test
    fun everyNDaysCountsFromTheStart() {
        assertTrue(everyDays(3).occursOn(friday, LocalDate(2026, 12, 14)))
        assertFalse(everyDays(3).occursOn(friday, LocalDate(2026, 12, 15)))
        assertTrue(everyDays(3).occursOn(friday, LocalDate(2027, 1, 1)), "across the new year")
    }

    @Test
    fun nextOccurrenceSkipsToTheRightDay() {
        assertEquals(LocalDate(2026, 12, 18), weekly.nextOccurrence(friday, LocalDate(2026, 12, 12)))
        assertEquals(LocalDate(2027, 1, 11), monthly.nextOccurrence(friday, LocalDate(2026, 12, 12)))
        assertEquals(friday, daily.nextOccurrence(friday, LocalDate(2026, 12, 1)), "future start is its own first occurrence")
    }

    @Test
    fun oneOffDateHasNoNextOccurrenceOncePassed() {
        assertNull(Recurrence.NONE.nextOccurrence(friday, LocalDate(2026, 12, 12)))
        assertEquals(friday, Recurrence.NONE.nextOccurrence(friday, friday))
    }

    @Test
    fun occurrencesBetweenListsEachMatchingDay() {
        val dates = everyDays(2).occurrencesBetween(friday, LocalDate(2026, 12, 10), LocalDate(2026, 12, 16))
        assertEquals(listOf(11, 13, 15), dates.map { it.dayOfMonth })
    }

    @Test
    fun intervalIsOnlyValidForEveryNDays() {
        assertTrue(everyDays(2).isValid())
        assertFalse(everyDays(1).isValid())
        assertFalse(Recurrence(RecurrenceType.EVERY_N_DAYS).isValid())
        assertFalse(Recurrence(RecurrenceType.DAILY, 3).isValid())
        assertTrue(Recurrence.NONE.isValid())
    }
}
