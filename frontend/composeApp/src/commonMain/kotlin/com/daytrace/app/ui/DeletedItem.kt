package com.daytrace.app.ui

/** Something just deleted from a list screen; the screen shows an undo snackbar for it. */
sealed interface DeletedItem {
    data class Task(val taskId: String) : DeletedItem
    data class Event(val eventId: String) : DeletedItem
}
