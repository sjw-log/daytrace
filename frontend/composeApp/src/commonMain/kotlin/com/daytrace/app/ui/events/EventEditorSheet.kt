package com.daytrace.app.ui.events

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
import com.daytrace.app.domain.event.EventValidationError
import com.daytrace.app.domain.model.Event
import com.daytrace.app.domain.model.EventInput
import com.daytrace.app.domain.model.Recurrence
import com.daytrace.app.ui.components.DaytraceDatePickerDialog
import com.daytrace.app.ui.components.DaytraceTimePickerDialog
import com.daytrace.app.ui.components.OptionChip
import com.daytrace.app.ui.components.RecurrenceChip
import com.daytrace.app.ui.formatShortDate
import com.daytrace.app.ui.formatTime
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

private enum class EventPicker { DATE, START_TIME, END_TIME }

/**
 * Add / edit an event (PLAN.md §1.5). Date and start time are required and come prefilled;
 * end time and memo are optional. [onSave] returns validation errors, or an empty set when saved.
 * For a new event, [initial] prefills the form (e.g. what was typed in quick add).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventEditorSheet(
    event: Event?,
    defaultDate: LocalDate,
    defaultStartTime: LocalTime,
    today: LocalDate,
    onSave: (EventInput) -> Set<EventValidationError>,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit,
    initial: EventInput? = null,
) {
    var title by remember { mutableStateOf(event?.title ?: initial?.title ?: "") }
    var memo by remember { mutableStateOf(event?.memo ?: initial?.memo ?: "") }
    // A repeating event opened from a list shows one occurrence; edit the series from its start date.
    var date by remember { mutableStateOf(event?.seriesStartDate ?: initial?.eventDate ?: defaultDate) }
    var startTime by remember { mutableStateOf(event?.startTime ?: initial?.startTime ?: defaultStartTime) }
    var endTime by remember { mutableStateOf(event?.endTime ?: initial?.endTime) }
    var recurrence by remember { mutableStateOf(event?.recurrence ?: initial?.recurrence ?: Recurrence.NONE) }
    var errors by remember { mutableStateOf(emptySet<EventValidationError>()) }
    var picker by remember { mutableStateOf<EventPicker?>(null) }
    val titleFocus = remember { FocusRequester() }

    if (event == null) {
        LaunchedEffect(Unit) { titleFocus.requestFocus() }
    }

    fun save() {
        errors = onSave(EventInput(title, date, startTime, endTime, memo, recurrence))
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
            Text(if (event == null) "일정 추가" else "일정 수정", style = MaterialTheme.typography.titleLarge)

            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    errors = errors - EventValidationError.BLANK_TITLE
                },
                label = { Text("일정") },
                singleLine = true,
                isError = EventValidationError.BLANK_TITLE in errors,
                supportingText = if (EventValidationError.BLANK_TITLE in errors) {
                    { Text(EventValidationError.BLANK_TITLE.message()) }
                } else {
                    null
                },
                modifier = Modifier.fillMaxWidth().focusRequester(titleFocus),
            )

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OptionChip(
                    label = formatShortDate(date, today),
                    selected = true,
                    icon = Icons.Outlined.CalendarToday,
                    onClick = { picker = EventPicker.DATE },
                )
                OptionChip(
                    label = "시작 ${formatTime(startTime)}",
                    selected = true,
                    icon = Icons.Outlined.Schedule,
                    onClick = { picker = EventPicker.START_TIME },
                )
                OptionChip(
                    label = endTime?.let { "종료 ${formatTime(it)}" } ?: "종료 시간",
                    selected = endTime != null,
                    icon = Icons.Outlined.Schedule,
                    onClick = { picker = EventPicker.END_TIME },
                    onClear = {
                        endTime = null
                        errors = errors - EventValidationError.END_NOT_AFTER_START
                    },
                )
                RecurrenceChip(recurrence = recurrence, start = date) {
                    recurrence = it
                    errors = errors - EventValidationError.INVALID_REPEAT_INTERVAL
                }
            }
            errors.firstOrNull { it != EventValidationError.BLANK_TITLE }?.let { error ->
                Text(error.message(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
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
        EventPicker.DATE -> DaytraceDatePickerDialog(
            initialDate = date,
            onConfirm = {
                date = it
                picker = null
            },
            onDismiss = { picker = null },
        )
        EventPicker.START_TIME -> DaytraceTimePickerDialog(
            initialTime = startTime,
            onConfirm = {
                startTime = it
                errors = errors - EventValidationError.END_NOT_AFTER_START
                picker = null
            },
            onDismiss = { picker = null },
        )
        EventPicker.END_TIME -> DaytraceTimePickerDialog(
            initialTime = endTime ?: LocalTime(minOf(startTime.hour + 1, 23), startTime.minute),
            onConfirm = {
                endTime = it
                errors = errors - EventValidationError.END_NOT_AFTER_START
                picker = null
            },
            onDismiss = { picker = null },
        )
        null -> Unit
    }
}

private fun EventValidationError.message(): String = when (this) {
    EventValidationError.BLANK_TITLE -> "일정 이름을 입력해 주세요"
    EventValidationError.MISSING_DATE -> "날짜를 정해 주세요"
    EventValidationError.MISSING_START_TIME -> "시작 시간을 정해 주세요"
    EventValidationError.END_NOT_AFTER_START -> "종료 시간은 시작 시간보다 늦어야 해요"
    EventValidationError.INVALID_REPEAT_INTERVAL -> "반복 간격을 다시 확인해 주세요"
}
