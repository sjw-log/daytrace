package com.daytrace.app.domain.time

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.datetime.Clock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration

/** The user's local "today", re-emitted after midnight so overdue state updates on its own. */
class CurrentDateProvider(
    private val clock: Clock,
    private val timeZone: () -> TimeZone = { TimeZone.currentSystemDefault() },
) {
    fun now(): LocalDateTime = clock.now().toLocalDateTime(timeZone())

    fun today(): LocalDate = now().date

    val currentDate: Flow<LocalDate> = flow {
        while (true) {
            val now = clock.now()
            val zone = timeZone()
            emit(now.toLocalDateTime(zone).date)
            delay(durationUntilNextDay(now, zone))
        }
    }.distinctUntilChanged()
}

internal fun durationUntilNextDay(now: Instant, timeZone: TimeZone): Duration {
    val nextDay = now.toLocalDateTime(timeZone).date.plus(1, DateTimeUnit.DAY)
    return nextDay.atStartOfDayIn(timeZone) - now
}
