package com.daytrace.app.domain.task

/**
 * Fractional ordering: moving one item only rewrites that item's value,
 * which keeps sync changes small (docs/DB_SCHEMA.md `sort_order`).
 */
object SortOrder {
    const val STEP = 1024.0

    fun after(last: Double?): Double = (last ?: 0.0) + STEP

    fun between(previous: Double?, next: Double?): Double = when {
        previous == null && next == null -> STEP
        previous == null -> next!! - STEP
        next == null -> previous + STEP
        else -> (previous + next) / 2
    }
}
