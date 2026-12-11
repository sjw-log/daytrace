package com.daytrace.app.domain.model

enum class Priority { HIGH, MEDIUM, LOW }

enum class RecurrenceType { NONE, DAILY, WEEKLY, MONTHLY, EVERY_N_DAYS }

/**
 * How a task or event repeats (PLAN.md §1.6). [interval] is only used by [RecurrenceType.EVERY_N_DAYS].
 * Weekly repeats on the start date's weekday; monthly on the start date's day of month.
 */
data class Recurrence(val type: RecurrenceType, val interval: Int? = null) {
    val isRepeating: Boolean get() = type != RecurrenceType.NONE

    companion object {
        val NONE = Recurrence(RecurrenceType.NONE)
        const val MIN_INTERVAL_DAYS = 2
        const val MAX_INTERVAL_DAYS = 365
    }
}
