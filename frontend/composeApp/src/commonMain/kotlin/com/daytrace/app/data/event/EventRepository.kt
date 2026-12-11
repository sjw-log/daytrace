package com.daytrace.app.data.event

import com.daytrace.app.data.local.event.EventDao
import com.daytrace.app.data.local.event.EventEntity
import com.daytrace.app.domain.event.validateEventInput
import com.daytrace.app.domain.model.Event
import com.daytrace.app.domain.model.EventInput
import com.daytrace.app.domain.model.Recurrence
import com.daytrace.app.domain.recurrence.occurrencesBetween
import com.daytrace.app.domain.recurrence.occursOn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.uuid.Uuid

/** Local source of truth for events. Same sync bookkeeping as TaskRepository. */
class EventRepository(
    private val eventDao: EventDao,
    private val clock: Clock,
    private val newId: () -> String = { Uuid.random().toString() },
) {
    /** One-off events on [date] plus the occurrences of repeating events that fall on it, by start time. */
    fun observeEventsOn(date: LocalDate): Flow<List<Event>> =
        combine(eventDao.observeOnDate(date), eventDao.observeRepeatingStartedBy(date)) { oneOff, repeating ->
            val occurrences = repeating.map { it.toEvent() }
                .filter { it.recurrence.occursOn(it.seriesStartDate, date) }
                .map { it.copy(eventDate = date) }
            (oneOff.map { it.toEvent() } + occurrences).sortedBy { it.startTime }
        }

    /** Every event occurrence in [from]..[to] inclusive, one entry per date, by date then start time. */
    fun observeEventsBetween(from: LocalDate, to: LocalDate): Flow<List<Event>> =
        combine(eventDao.observeBetween(from, to), eventDao.observeRepeatingStartedBy(to)) { oneOff, repeating ->
            val occurrences = repeating.map { it.toEvent() }.flatMap { event ->
                event.recurrence.occurrencesBetween(event.seriesStartDate, from, to).map { event.copy(eventDate = it) }
            }
            (oneOff.map { it.toEvent() } + occurrences).sortedWith(compareBy<Event> { it.eventDate }.thenBy { it.startTime })
        }

    suspend fun addEvent(input: EventInput): String {
        requireValid(input)
        val now = clock.now()
        val id = newId()
        eventDao.upsert(
            EventEntity(
                id = id,
                title = input.title.trim(),
                memo = input.memo.normalizedMemo(),
                eventDate = input.eventDate!!,
                startTime = input.startTime!!,
                endTime = input.endTime,
                recurrenceType = input.recurrence.type,
                recurrenceInterval = input.recurrence.interval,
                createdAt = now,
                updatedAt = now,
            ),
        )
        return id
    }

    /** Edits apply to the whole series (PLAN.md D19). */
    suspend fun updateEvent(id: String, input: EventInput) {
        requireValid(input)
        val entity = eventDao.findById(id)?.takeIf { it.deletedAt == null } ?: return
        eventDao.upsert(
            entity.copy(
                title = input.title.trim(),
                memo = input.memo.normalizedMemo(),
                eventDate = input.eventDate!!,
                startTime = input.startTime!!,
                endTime = input.endTime,
                recurrenceType = input.recurrence.type,
                recurrenceInterval = input.recurrence.interval,
                updatedAt = clock.now(),
                pendingSync = true,
            ),
        )
    }

    /** New times from a calendar drag. A repeating event moves as a whole series (PLAN.md D19). */
    suspend fun setTimes(id: String, start: LocalTime, end: LocalTime?) {
        require(end == null || end > start) { "End must be after start" }
        val entity = eventDao.findById(id)?.takeIf { it.deletedAt == null } ?: return
        eventDao.upsert(entity.copy(startTime = start, endTime = end, updatedAt = clock.now(), pendingSync = true))
    }

    suspend fun delete(id: String) {
        val entity = eventDao.findById(id)?.takeIf { it.deletedAt == null } ?: return
        val now = clock.now()
        eventDao.upsert(entity.copy(deletedAt = now, updatedAt = now, pendingSync = true))
    }

    suspend fun restore(id: String) {
        val entity = eventDao.findById(id)?.takeIf { it.deletedAt != null } ?: return
        eventDao.upsert(entity.copy(deletedAt = null, updatedAt = clock.now(), pendingSync = true))
    }

    private fun requireValid(input: EventInput) {
        val errors = validateEventInput(input)
        require(errors.isEmpty()) { "Invalid event input: $errors" }
    }

    private fun String?.normalizedMemo(): String? = this?.trim()?.takeIf { it.isNotEmpty() }
}

internal fun EventEntity.toEvent() = Event(
    id = id,
    title = title,
    memo = memo,
    eventDate = eventDate,
    startTime = startTime,
    endTime = endTime,
    createdAt = createdAt,
    recurrence = Recurrence(recurrenceType, recurrenceInterval),
    seriesStartDate = eventDate,
)
