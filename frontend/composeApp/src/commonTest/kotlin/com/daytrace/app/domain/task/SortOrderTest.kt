package com.daytrace.app.domain.task

import com.daytrace.app.testing.task
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SortOrderTest {
    @Test
    fun firstItemGetsOneStep() {
        assertEquals(SortOrder.STEP, SortOrder.after(null))
    }

    @Test
    fun appendGoesOneStepAfterLast() {
        assertEquals(3072.0, SortOrder.after(2048.0))
    }

    @Test
    fun betweenTwoItemsIsTheMidpoint() {
        assertEquals(1536.0, SortOrder.between(1024.0, 2048.0))
    }

    @Test
    fun movingToTopGoesBeforeFirst() {
        assertTrue(SortOrder.between(null, 1024.0) < 1024.0)
    }

    @Test
    fun movingToBottomGoesAfterLast() {
        assertTrue(SortOrder.between(2048.0, null) > 2048.0)
    }

    @Test
    fun forMoveUsesNeighborsSortOrders() {
        val tasks = listOf(task("a", sortOrder = 1024.0), task("b", sortOrder = 2048.0))
        assertEquals(1536.0, SortOrder.forMove(tasks, previousTaskId = "a", nextTaskId = "b"))
        assertEquals(0.0, SortOrder.forMove(tasks, previousTaskId = null, nextTaskId = "a"))
    }
}
