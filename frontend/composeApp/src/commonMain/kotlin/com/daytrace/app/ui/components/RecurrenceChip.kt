package com.daytrace.app.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.daytrace.app.domain.model.Recurrence
import com.daytrace.app.domain.model.RecurrenceType
import com.daytrace.app.ui.formatRecurrence
import kotlinx.datetime.LocalDate

/** "반복" option in the task and event editors (PLAN.md §1.6). [start] names the weekday / day of month. */
@Composable
fun RecurrenceChip(recurrence: Recurrence, start: LocalDate?, onChange: (Recurrence) -> Unit) {
    var showPicker by remember { mutableStateOf(false) }
    OptionChip(
        label = if (recurrence.isRepeating) formatRecurrence(recurrence, start) else "반복",
        selected = recurrence.isRepeating,
        icon = Icons.Outlined.Repeat,
        onClick = { showPicker = true },
        onClear = { onChange(Recurrence.NONE) },
    )
    if (showPicker) {
        RecurrencePickerDialog(
            initial = recurrence,
            start = start,
            onConfirm = {
                onChange(it)
                showPicker = false
            },
            onDismiss = { showPicker = false },
        )
    }
}

@Composable
private fun RecurrencePickerDialog(
    initial: Recurrence,
    start: LocalDate?,
    onConfirm: (Recurrence) -> Unit,
    onDismiss: () -> Unit,
) {
    var type by remember { mutableStateOf(initial.type) }
    var intervalText by remember { mutableStateOf((initial.interval ?: 2).toString()) }
    var intervalError by remember { mutableStateOf(false) }

    fun confirm() {
        if (type != RecurrenceType.EVERY_N_DAYS) {
            onConfirm(Recurrence(type))
            return
        }
        val interval = intervalText.toIntOrNull()
        if (interval == null || interval !in Recurrence.MIN_INTERVAL_DAYS..Recurrence.MAX_INTERVAL_DAYS) {
            intervalError = true
        } else {
            onConfirm(Recurrence(type, interval))
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("반복") },
        text = {
            Column(modifier = Modifier.selectableGroup()) {
                RecurrenceType.entries.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .selectable(selected = type == option, onClick = { type = option }, role = Role.RadioButton),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = type == option, onClick = null)
                        Text(
                            text = if (option == RecurrenceType.EVERY_N_DAYS) "N일마다" else formatRecurrence(Recurrence(option), start),
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(start = 12.dp),
                        )
                    }
                }
                if (type == RecurrenceType.EVERY_N_DAYS) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 48.dp)) {
                        OutlinedTextField(
                            value = intervalText,
                            onValueChange = {
                                intervalText = it.filter(Char::isDigit).take(3)
                                intervalError = false
                            },
                            singleLine = true,
                            isError = intervalError,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.width(88.dp),
                        )
                        Text("일마다", modifier = Modifier.padding(start = 8.dp))
                    }
                    if (intervalError) {
                        Text(
                            text = "${Recurrence.MIN_INTERVAL_DAYS}~${Recurrence.MAX_INTERVAL_DAYS} 사이로 입력해 주세요",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(start = 48.dp, top = 4.dp),
                        )
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = ::confirm) { Text("확인") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("취소") } },
    )
}
