package com.daytrace.app.ui.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import com.daytrace.app.domain.model.Priority
import com.daytrace.app.domain.model.Recurrence
import com.daytrace.app.domain.model.Task
import com.daytrace.app.domain.model.TaskInput
import com.daytrace.app.domain.task.TaskValidationError
import com.daytrace.app.ui.components.DaytraceDatePickerDialog
import com.daytrace.app.ui.components.DaytraceTimePickerDialog
import com.daytrace.app.ui.components.OptionChip
import com.daytrace.app.ui.components.RecurrenceChip
import com.daytrace.app.ui.formatShortDate
import com.daytrace.app.ui.formatTime
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

private enum class PickerTarget { DATE, START_TIME, END_TIME }

/**
 * Add / edit a task. Only the title is required; date, time, priority and memo are optional
 * (PLAN.md §1.4). [onSave] returns validation errors, or an empty set when the task was saved.
 * For a new task, [initial] prefills the form (e.g. what was typed in quick add).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskEditorSheet(
    task: Task?,
    defaultDate: LocalDate?,
    today: LocalDate,
    onSave: (TaskInput) -> Set<TaskValidationError>,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit,
    initial: TaskInput? = null,
) {
    var title by remember { mutableStateOf(task?.title ?: initial?.title ?: "") }
    var memo by remember { mutableStateOf(task?.memo ?: initial?.memo ?: "") }
    // A repeating task opened from a list shows one occurrence; edit the series from its start date.
    var dueDate by remember { mutableStateOf(if (task != null) task.seriesStartDate else initial?.dueDate ?: defaultDate) }
    var startTime by remember { mutableStateOf(task?.startTime ?: initial?.startTime) }
    var endTime by remember { mutableStateOf(task?.endTime ?: initial?.endTime) }
    var priority by remember { mutableStateOf(task?.priority ?: initial?.priority ?: Priority.MEDIUM) }
    var recurrence by remember { mutableStateOf(task?.recurrence ?: initial?.recurrence ?: Recurrence.NONE) }
    var errors by remember { mutableStateOf(emptySet<TaskValidationError>()) }
    var picker by remember { mutableStateOf<PickerTarget?>(null) }
    val titleFocus = remember { FocusRequester() }

    if (task == null) {
        LaunchedEffect(Unit) { titleFocus.requestFocus() }
    }

    fun save() {
        errors = onSave(TaskInput(title, memo, dueDate, startTime, endTime, priority, recurrence))
        if (errors.isEmpty()) onDismiss()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(if (task == null) "할 일 추가" else "할 일 수정", style = MaterialTheme.typography.titleLarge)

            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    errors = errors - TaskValidationError.BLANK_TITLE
                },
                label = { Text("할 일") },
                singleLine = true,
                isError = TaskValidationError.BLANK_TITLE in errors,
                supportingText = errorText(errors, TaskValidationError.BLANK_TITLE),
                modifier = Modifier.fillMaxWidth().focusRequester(titleFocus),
            )

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OptionChip(
                    label = dueDate?.let { formatShortDate(it, today) } ?: "날짜 없음",
                    selected = dueDate != null,
                    icon = Icons.Outlined.CalendarToday,
                    onClick = { picker = PickerTarget.DATE },
                    onClear = {
                        // Times and repetition only make sense with a date.
                        dueDate = null
                        startTime = null
                        endTime = null
                        recurrence = Recurrence.NONE
                    },
                )
                if (dueDate != null) {
                    OptionChip(
                        label = startTime?.let { "시작 ${formatTime(it)}" } ?: "시작 시간",
                        selected = startTime != null,
                        icon = Icons.Outlined.Schedule,
                        onClick = { picker = PickerTarget.START_TIME },
                        onClear = {
                            startTime = null
                            endTime = null
                        },
                    )
                }
                if (startTime != null) {
                    OptionChip(
                        label = endTime?.let { "종료 ${formatTime(it)}" } ?: "종료 시간",
                        selected = endTime != null,
                        icon = Icons.Outlined.Schedule,
                        onClick = { picker = PickerTarget.END_TIME },
                        onClear = { endTime = null },
                    )
                }
                if (dueDate != null) {
                    RecurrenceChip(recurrence = recurrence, start = dueDate) {
                        recurrence = it
                        errors = errors - TaskValidationError.INVALID_REPEAT_INTERVAL - TaskValidationError.REPEAT_WITHOUT_DATE
                    }
                }
            }
            val timeError = errors.firstOrNull { it != TaskValidationError.BLANK_TITLE }
            if (timeError != null) {
                Text(timeError.message(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("우선순위", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                PriorityPicker(priority, onSelect = { priority = it })
            }

            OutlinedTextField(
                value = memo,
                onValueChange = { memo = it },
                label = { Text("메모 (선택)") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onDelete != null) {
                    TextButton(onClick = {
                        onDelete()
                        onDismiss()
                    }) { Text("삭제", color = MaterialTheme.colorScheme.error) }
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onDismiss) { Text("취소") }
                Button(onClick = ::save) { Text("저장") }
            }
        }
    }

    when (picker) {
        PickerTarget.DATE -> DaytraceDatePickerDialog(
            initialDate = dueDate ?: today,
            onConfirm = {
                dueDate = it
                errors = errors - TaskValidationError.TIME_WITHOUT_DATE
                picker = null
            },
            onDismiss = { picker = null },
        )
        PickerTarget.START_TIME -> DaytraceTimePickerDialog(
            initialTime = startTime,
            onConfirm = {
                startTime = it
                errors = errors - TaskValidationError.END_NOT_AFTER_START - TaskValidationError.END_WITHOUT_START
                picker = null
            },
            onDismiss = { picker = null },
        )
        PickerTarget.END_TIME -> DaytraceTimePickerDialog(
            initialTime = endTime ?: startTime?.let { LocalTime((it.hour + 1) % 24, it.minute) },
            onConfirm = {
                endTime = it
                errors = errors - TaskValidationError.END_NOT_AFTER_START
                picker = null
            },
            onDismiss = { picker = null },
        )
        null -> Unit
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PriorityPicker(selected: Priority, onSelect: (Priority) -> Unit) {
    val options = listOf(Priority.HIGH to "높음", Priority.MEDIUM to "보통", Priority.LOW to "낮음")
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        options.forEachIndexed { index, (priority, label) ->
            SegmentedButton(
                selected = selected == priority,
                onClick = { onSelect(priority) },
                shape = SegmentedButtonDefaults.itemShape(index, options.size),
            ) { Text(label) }
        }
    }
}

private fun errorText(errors: Set<TaskValidationError>, error: TaskValidationError): (@Composable () -> Unit)? =
    if (error in errors) {
        { Text(error.message()) }
    } else {
        null
    }

private fun TaskValidationError.message(): String = when (this) {
    TaskValidationError.BLANK_TITLE -> "할 일을 입력해 주세요"
    TaskValidationError.TIME_WITHOUT_DATE -> "시간을 정하려면 날짜가 필요해요"
    TaskValidationError.END_WITHOUT_START -> "시작 시간을 먼저 정해 주세요"
    TaskValidationError.END_NOT_AFTER_START -> "종료 시간은 시작 시간보다 늦어야 해요"
    TaskValidationError.REPEAT_WITHOUT_DATE -> "반복하려면 시작 날짜가 필요해요"
    TaskValidationError.INVALID_REPEAT_INTERVAL -> "반복 간격을 다시 확인해 주세요"
}
