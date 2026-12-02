package com.daytrace.app.data.event

import com.daytrace.app.data.local.event.EventDao
import com.daytrace.app.data.local.event.EventEntity
import com.daytrace.app.domain.event.validateEventInput
import com.daytrace.app.domain.model.Event
import com.daytrace.app.domain.model.EventInput
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlin.uuid.Uuid

/** Local source of truth for events. Same sync bookkeeping as TaskRepository. */
class EventRepository(
    private val eventDao: EventDao,
    private val clock: Clock,
    private val newId: () -> String = { Uuid.random().toString() },
) {
    fun observeEventsOn(date: LocalDate): Flow<List<Event>> =
        eventDao.observeOnDate(date).map { entities -> entities.map { it.toEvent() } }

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
                createdAt = now,
                updatedAt = now,
            ),
        )
        return id
    }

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
                updatedAt = clock.now(),
                pendingSync = true,
            ),
        )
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
)
