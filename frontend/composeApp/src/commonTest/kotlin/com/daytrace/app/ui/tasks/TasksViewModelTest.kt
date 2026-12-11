package com.daytrace.app.ui.tasks

import com.daytrace.app.data.task.TaskRepository
import com.daytrace.app.domain.model.TaskInput
import com.daytrace.app.domain.task.TaskFilter
import com.daytrace.app.domain.task.TaskSort
import com.daytrace.app.domain.task.TaskValidationError
import com.daytrace.app.domain.time.CurrentDateProvider
import com.daytrace.app.testing.FakeClock
import com.daytrace.app.testing.FakeTaskDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class TasksViewModelTest {
    private val today = LocalDate(2026, 12, 1)
    private val clock = FakeClock()
    private val repository = TaskRepository(FakeTaskDao(), clock)
    private val viewModel by lazy {
        TasksViewModel(repository, CurrentDateProvider(clock) { TimeZone.UTC })
    }

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private suspend fun visibleTitles(): List<String> =
        viewModel.uiState.first { !it.isLoading }.tasks.map { it.title }

    @Test
    fun startsOnTodayWithManualSort() = runTest {
        val collector = backgroundScope.launch { viewModel.uiState.collect {} }
        val state = viewModel.uiState.first { !it.isLoading }
        assertEquals(TaskFilter.TODAY, state.filter)
        assertEquals(TaskSort.MANUAL, state.sort)
        assertTrue(state.canReorder)
        collector.cancel()
    }

    @Test
    fun filtersSwitchBetweenTodayAndInbox() = runTest {
        backgroundScope.launch { viewModel.uiState.collect {} }
        repository.addTask(TaskInput("오늘 일", dueDate = today))
        repository.addTask(TaskInput("언젠가 할 일"))

        assertEquals(listOf("오늘 일"), visibleTitles())
        viewModel.selectFilter(TaskFilter.INBOX)
        assertEquals(listOf("언젠가 할 일"), visibleTitles())
    }

    @Test
    fun invalidInputIsNotSaved() = runTest {
        backgroundScope.launch { viewModel.uiState.collect {} }
        val errors = viewModel.saveTask(null, TaskInput("  "))

        assertEquals(setOf(TaskValidationError.BLANK_TITLE), errors)
        viewModel.selectFilter(TaskFilter.INBOX)
        assertTrue(visibleTitles().isEmpty())
    }

    @Test
    fun deleteEmitsUndoEventAndUndoRestores() = runTest {
        backgroundScope.launch { viewModel.uiState.collect {} }
        val id = repository.addTask(TaskInput("운동", dueDate = today))

        viewModel.delete(id)
        assertEquals(TasksEvent.TaskDeleted(id), viewModel.events.first())
        assertTrue(visibleTitles().isEmpty())

        viewModel.undoDelete(id)
        assertEquals(listOf("운동"), visibleTitles())
    }

    @Test
    fun draggingToTopPutsTaskFirst() = runTest {
        backgroundScope.launch { viewModel.uiState.collect {} }
        val first = repository.addTask(TaskInput("첫째", dueDate = today))
        val second = repository.addTask(TaskInput("둘째", dueDate = today))
        assertEquals(listOf("첫째", "둘째"), visibleTitles())

        viewModel.moveTask(second, previousTaskId = null, nextTaskId = first)
        assertEquals(listOf("둘째", "첫째"), visibleTitles())
    }

    @Test
    fun filterChipsCountOpenItemsPerList() = runTest {
        backgroundScope.launch { viewModel.uiState.collect {} }
        repository.addTask(TaskInput("오늘 일", dueDate = today))
        val done = repository.addTask(TaskInput("끝낸 일", dueDate = today))
        repository.setCompleted(done, true)
        repository.addTask(TaskInput("언젠가 할 일"))
        repository.addTask(TaskInput("어제 일", dueDate = LocalDate(2026, 11, 30)))

        val counts = viewModel.uiState.first { !it.isLoading && it.openCounts.isNotEmpty() }.openCounts
        assertEquals(1, counts[TaskFilter.TODAY], "completed tasks are not counted")
        assertEquals(1, counts[TaskFilter.INBOX])
        assertEquals(1, counts[TaskFilter.OVERDUE])
        assertEquals(0, counts[TaskFilter.UPCOMING])
        assertEquals(null, counts[TaskFilter.DONE], "Done has no count")
    }

    @Test
    fun newTasksFromTodayDefaultToToday() = runTest {
        assertEquals(today, viewModel.defaultDateForNewTask())
        viewModel.selectFilter(TaskFilter.INBOX)
        assertEquals(null, viewModel.defaultDateForNewTask())
    }
}
