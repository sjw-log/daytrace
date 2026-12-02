package com.daytrace.app.domain.event

import com.daytrace.app.domain.model.EventInput

enum class EventValidationError {
    BLANK_TITLE,
    MISSING_DATE,
    MISSING_START_TIME,
    END_NOT_AFTER_START,
}

/** Events need a date and a start time; an end time, if given, must be later the same day. */
fun validateEventInput(input: EventInput): Set<EventValidationError> = buildSet {
    if (input.title.isBlank()) add(EventValidationError.BLANK_TITLE)
    if (input.eventDate == null) add(EventValidationError.MISSING_DATE)
    if (input.startTime == null) add(EventValidationError.MISSING_START_TIME)
    if (input.startTime != null && input.endTime != null && input.endTime <= input.startTime) {
        add(EventValidationError.END_NOT_AFTER_START)
    }
}
