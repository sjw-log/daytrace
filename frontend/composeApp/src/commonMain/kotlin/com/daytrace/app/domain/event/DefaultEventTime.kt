package com.daytrace.app.domain.event

import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime

/** New events start at the next full hour (14:20 -> 15:00), capped at 23:00 so they stay on the same day. */
fun defaultEventStartTime(now: LocalDateTime): LocalTime =
    LocalTime(hour = minOf(now.hour + 1, 23), minute = 0)
