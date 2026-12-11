package com.daytrace.app.ui.quickadd

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Flag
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.daytrace.app.domain.model.Priority
import com.daytrace.app.ui.components.DaytraceDatePickerDialog
import com.daytrace.app.ui.components.DaytraceTimePickerDialog
import com.daytrace.app.ui.components.OptionChip
import com.daytrace.app.ui.formatShortDate
import com.daytrace.app.ui.formatTime
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

private enum class QuickAddPicker { DATE, TIME }

/**
 * One-line capture for every tab (PLAN.md §1.3): pick 할 일 / 일정 / 메모, type a title, save.
 * Options are chips; "자세히" hands the form to the full editor.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickAddSheet(
    initialForm: QuickAddForm,
    today: LocalDate,
    defaultEventTime: LocalTime,
    onSave: (QuickAddForm) -> QuickAddResult,
    onSaved: (message: String) -> Unit,
    onOpenDetails: (QuickAddForm) -> Unit,
    onDismiss: () -> Unit,
) {
    var form by remember { mutableStateOf(initialForm) }
    var errors by remember { mutableStateOf(emptySet<QuickAddError>()) }
    var picker by remember { mutableStateOf<QuickAddPicker?>(null) }
    val titleFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { titleFocus.requestFocus() }

    fun update(newForm: QuickAddForm) {
        form = newForm
        errors = emptySet()
    }

    fun save() {
        when (val result = onSave(form)) {
            is QuickAddResult.Saved -> {
                onSaved(result.message)
                onDismiss()
            }
            is QuickAddResult.Invalid -> errors = result.errors
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TypePicker(form.type) { update(form.withType(it, today, defaultEventTime)) }

            OutlinedTextField(
                value = form.title,
                onValueChange = { update(form.copy(title = it)) },
                placeholder = { Text(form.type.placeholder()) },
                singleLine = true,
                isError = QuickAddError.BLANK_TITLE in errors,
                supportingText = if (QuickAddError.BLANK_TITLE in errors) {
                    { Text(form.type.blankTitleMessage()) }
                } else {
                    null
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { save() }),
                modifier = Modifier.fillMaxWidth().focusRequester(titleFocus),
            )

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val dateLabel = form.date?.let { formatShortDate(it, today) }
                when (form.type) {
                    QuickAddType.TASK -> {
                        OptionChip(
                            label = dateLabel ?: "날짜 추가",
                            selected = form.date != null,
                            icon = Icons.Outlined.CalendarToday,
                            onClick = { picker = QuickAddPicker.DATE },
                            onClear = { update(form.withDate(null)) },
                        )
                        if (form.date != null) {
                            OptionChip(
                                label = form.time?.let(::formatTime) ?: "시간",
                                selected = form.time != null,
                                icon = Icons.Outlined.Schedule,
                                onClick = { picker = QuickAddPicker.TIME },
                                onClear = { update(form.copy(time = null)) },
                            )
                        }
                        OptionChip(
                            label = "우선순위 ${form.priority.label()}",
                            selected = form.priority != Priority.MEDIUM,
                            icon = Icons.Outlined.Flag,
                            onClick = { update(form.copy(priority = form.priority.next())) },
                        )
                    }
                    QuickAddType.EVENT -> {
                        OptionChip(
                            label = dateLabel ?: "날짜",
                            selected = true,
                            icon = Icons.Outlined.CalendarToday,
                            onClick = { picker = QuickAddPicker.DATE },
                        )
                        OptionChip(
                            label = form.time?.let(::formatTime) ?: "시작 시간",
                            selected = true,
                            icon = Icons.Outlined.Schedule,
                            onClick = { picker = QuickAddPicker.TIME },
                        )
                    }
                    QuickAddType.NOTE -> OptionChip(
                        label = dateLabel?.let { "$it 연결" } ?: "날짜 연결",
                        selected = form.date != null,
                        icon = Icons.Outlined.CalendarToday,
                        onClick = { picker = QuickAddPicker.DATE },
                        onClear = { update(form.withDate(null)) },
                    )
                }
            }
            if (form.type == QuickAddType.TASK && form.date == null) {
                Text(
                    text = "날짜를 정하지 않으면 Inbox에 저장돼요",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            (errors - QuickAddError.BLANK_TITLE).firstOrNull()?.let { error ->
                Text(error.message(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { onOpenDetails(form) }) { Text("자세히") }
                Spacer(Modifier.weight(1f))
                Button(onClick = ::save) { Text("저장") }
            }
        }
    }

    when (picker) {
        QuickAddPicker.DATE -> DaytraceDatePickerDialog(
            initialDate = form.date ?: today,
            onConfirm = {
                update(form.withDate(it))
                picker = null
            },
            onDismiss = { picker = null },
        )
        QuickAddPicker.TIME -> DaytraceTimePickerDialog(
            initialTime = form.time ?: defaultEventTime,
            onConfirm = {
                update(form.copy(time = it))
                picker = null
            },
            onDismiss = { picker = null },
        )
        null -> Unit
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TypePicker(selected: QuickAddType, onSelect: (QuickAddType) -> Unit) {
    val types = QuickAddType.entries
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        types.forEachIndexed { index, type ->
            SegmentedButton(
                selected = selected == type,
                onClick = { onSelect(type) },
                shape = SegmentedButtonDefaults.itemShape(index, types.size),
            ) { Text(type.label()) }
        }
    }
}

private fun QuickAddType.label(): String = when (this) {
    QuickAddType.TASK -> "할 일"
    QuickAddType.EVENT -> "일정"
    QuickAddType.NOTE -> "메모"
}

private fun QuickAddType.placeholder(): String = when (this) {
    QuickAddType.TASK -> "무엇을 해야 하나요?"
    QuickAddType.EVENT -> "어떤 일정인가요?"
    QuickAddType.NOTE -> "메모 제목"
}

private fun QuickAddType.blankTitleMessage(): String = when (this) {
    QuickAddType.TASK -> "할 일을 입력해 주세요"
    QuickAddType.EVENT -> "일정 이름을 입력해 주세요"
    QuickAddType.NOTE -> "메모 제목을 입력해 주세요"
}

private fun QuickAddError.message(): String = when (this) {
    QuickAddError.BLANK_TITLE -> "내용을 입력해 주세요"
    QuickAddError.MISSING_DATE -> "날짜를 정해 주세요"
    QuickAddError.MISSING_TIME -> "시작 시간을 정해 주세요"
    QuickAddError.END_NOT_AFTER_START -> "종료 시간은 시작 시간보다 늦어야 해요"
}

private fun Priority.label(): String = when (this) {
    Priority.HIGH -> "높음"
    Priority.MEDIUM -> "보통"
    Priority.LOW -> "낮음"
}

/** Tapping the chip cycles 보통 → 높음 → 낮음 → 보통. */
private fun Priority.next(): Priority = when (this) {
    Priority.MEDIUM -> Priority.HIGH
    Priority.HIGH -> Priority.LOW
    Priority.LOW -> Priority.MEDIUM
}
