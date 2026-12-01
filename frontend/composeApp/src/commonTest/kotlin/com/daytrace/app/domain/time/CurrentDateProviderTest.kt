package com.daytrace.app.domain.time

import com.daytrace.app.testing.FakeClock
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes

class CurrentDateProviderTest {
    private val seoul = TimeZone.of("Asia/Seoul")

    @Test
    fun todayUsesTheUsersTimeZone() {
        // 15:30 UTC is already the next day (00:30) in Seoul.
        val clock = FakeClock(Instant.parse("2026-12-01T15:30:00Z"))
        val provider = CurrentDateProvider(clock) { seoul }
        assertEquals(LocalDate(2026, 12, 2), provider.today())
    }

    @Test
    fun nextDayStartsAtLocalMidnight() {
        // 23:59 in Seoul -> one minute until the date changes.
        val now = Instant.parse("2026-12-01T14:59:00Z")
        assertEquals(1.minutes, durationUntilNextDay(now, seoul))
    }
}
