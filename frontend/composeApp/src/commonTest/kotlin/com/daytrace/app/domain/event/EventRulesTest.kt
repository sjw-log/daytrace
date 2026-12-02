package com.daytrace.app.domain.event

import com.daytrace.app.domain.model.EventInput
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class EventRulesTest {
    private val date = LocalDate(2026, 12, 2)

    @Test
    fun dateAndStartTimeAreEnough() {
        assertTrue(validateEventInput(EventInput("병원", date, LocalTime(14, 0))).isEmpty())
    }

    @Test
    fun titleDateAndStartTimeAreRequired() {
        assertEquals(
            setOf(
                EventValidationError.BLANK_TITLE,
                EventValidationError.MISSING_DATE,
                EventValidationError.MISSING_START_TIME,
            ),
            validateEventInput(EventInput(" ", eventDate = null, startTime = null)),
        )
    }

    @Test
    fun endMustBeAfterStart() {
        val input = EventInput("회의", date, LocalTime(14, 0), endTime = LocalTime(13, 0))
        assertEquals(setOf(EventValidationError.END_NOT_AFTER_START), validateEventInput(input))
    }

    @Test
    fun defaultStartIsNextFullHour() {
        assertEquals(LocalTime(15, 0), defaultEventStartTime(LocalDateTime(2026, 12, 2, 14, 20)))
    }

    @Test
    fun defaultStartStaysOnTheSameDayLateAtNight() {
        assertEquals(LocalTime(23, 0), defaultEventStartTime(LocalDateTime(2026, 12, 2, 23, 40)))
    }
}
