package com.daytrace.app.testing

import com.daytrace.app.data.local.event.EventDao
import com.daytrace.app.data.local.event.EventEntity
import com.daytrace.app.domain.model.Event
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

fun event(id: String, date: LocalDate, start: LocalTime, end: LocalTime? = null) = Event(
    id = id,
    title = "event $id",
    memo = null,
    eventDate = date,
    startTime = start,
    endTime = end,
    createdAt = BASE_INSTANT,
)

/** In-memory EventDao with the same visible behavior as the Room queries. */
class FakeEventDao : EventDao {
    private val rows = MutableStateFlow<Map<String, EventEntity>>(emptyMap())

    override fun observeOnDate(date: LocalDate): Flow<List<EventEntity>> = rows.map { map ->
        map.values.filter { it.deletedAt == null && it.eventDate == date }.sortedBy { it.startTime }
    }

    override suspend fun findById(id: String): EventEntity? = rows.value[id]

    override suspend fun upsert(event: EventEntity) {
        rows.value = rows.value + (event.id to event)
    }
}
