package com.daytrace.app.domain.recurrence

import com.daytrace.app.domain.model.Recurrence
import com.daytrace.app.domain.model.RecurrenceType
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus

/** Valid when EVERY_N_DAYS has an interval in range and other types have none. */
fun Recurrence.isValid(): Boolean = when (type) {
    RecurrenceType.EVERY_N_DAYS -> interval != null && interval in Recurrence.MIN_INTERVAL_DAYS..Recurrence.MAX_INTERVAL_DAYS
    else -> interval == null
}

/** Whether a series that starts on [start] has an occurrence on [date]. Never before [start]. */
fun Recurrence.occursOn(start: LocalDate, date: LocalDate): Boolean {
    if (date < start) return false
    return when (type) {
        RecurrenceType.NONE -> date == start
        RecurrenceType.DAILY -> true
        RecurrenceType.WEEKLY -> date.dayOfWeek == start.dayOfWeek
        RecurrenceType.MONTHLY -> date.dayOfMonth == monthlyDay(start.dayOfMonth, date.year, date.monthNumber)
        RecurrenceType.EVERY_N_DAYS -> {
            val step = interval ?: return false
            start.daysUntil(date) % step == 0
        }
    }
}

/** First occurrence on or after [from], or null if there is none (a one-off date already passed). */
fun Recurrence.nextOccurrence(start: LocalDate, from: LocalDate): LocalDate? {
    if (type == RecurrenceType.NONE) return start.takeIf { it >= from }
    var date = maxOf(start, from)
    // Every repeating type occurs at least once within this window (monthly: 31 days, every N: N days).
    repeat(MAX_SEARCH_DAYS) {
        if (occursOn(start, date)) return date
        date = date.plus(1, DateTimeUnit.DAY)
    }
    return null
}

/** Occurrences in [from]..[to] inclusive, in date order. */
fun Recurrence.occurrencesBetween(start: LocalDate, from: LocalDate, to: LocalDate): List<LocalDate> {
    val result = mutableListOf<LocalDate>()
    var date = maxOf(start, from)
    while (date <= to) {
        if (occursOn(start, date)) result += date
        date = date.plus(1, DateTimeUnit.DAY)
    }
    return result
}

/** "Day 31 every month" lands on the last day of shorter months (PLAN.md §1.6). */
private fun monthlyDay(startDay: Int, year: Int, month: Int): Int = minOf(startDay, lengthOfMonth(year, month))

private fun lengthOfMonth(year: Int, month: Int): Int {
    val first = LocalDate(year, month, 1)
    return first.daysUntil(first.plus(1, DateTimeUnit.MONTH))
}

private const val MAX_SEARCH_DAYS = Recurrence.MAX_INTERVAL_DAYS + 1
