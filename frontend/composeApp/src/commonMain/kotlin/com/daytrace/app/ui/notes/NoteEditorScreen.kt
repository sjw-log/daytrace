package com.daytrace.app.ui.notes

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.daytrace.app.domain.model.ChecklistItem
import com.daytrace.app.ui.components.DaytraceDatePickerDialog
import com.daytrace.app.ui.components.OptionChip
import com.daytrace.app.ui.components.ScreenHorizontalPadding
import com.daytrace.app.ui.formatShortDate
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** Full-screen note editor without a save button: changes are saved automatically (PLAN.md D30). */
@Composable
fun NoteEditorScreen(
    noteId: String?,
    onClose: () -> Unit,
    onDeleted: (deletedNoteId: String?) -> Unit,
    viewModel: NoteEditorViewModel = koinViewModel { parametersOf(NoteEditorArgs(noteId)) },
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val draft = uiState.draft
    var showDatePicker by remember { mutableStateOf(false) }
    val titleFocus = remember { FocusRequester() }

    if (noteId == null) {
        LaunchedEffect(Unit) { titleFocus.requestFocus() }
    }

    Column(modifier = Modifier.fillMaxSize().imePadding()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onClose) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "뒤로")
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { viewModel.setPinned(!draft.pinned) }) {
                Icon(
                    Icons.Outlined.PushPin,
                    contentDescription = if (draft.pinned) "고정 해제" else "상단 고정",
                    tint = if (draft.pinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = { showDatePicker = true }) {
                Icon(Icons.Outlined.CalendarToday, contentDescription = "날짜 연결")
            }
            IconButton(onClick = { viewModel.delete(onDeleted) }) {
                Icon(Icons.Outlined.Delete, contentDescription = "삭제")
            }
        }

        if (uiState.isLoading) return@Column

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ScreenHorizontalPadding - 16.dp)
                .padding(bottom = 24.dp),
        ) {
            val today = uiState.today
            draft.linkedDate?.let { date ->
                Row(modifier = Modifier.padding(start = 16.dp)) {
                    OptionChip(
                        label = if (today != null) formatShortDate(date, today) else date.toString(),
                        selected = true,
                        icon = Icons.Outlined.CalendarToday,
                        onClick = { showDatePicker = true },
                        onClear = { viewModel.setLinkedDate(null) },
                    )
                }
            }

            PlainTextField(
                value = draft.title,
                onValueChange = viewModel::updateTitle,
                placeholder = "제목",
                textStyle = MaterialTheme.typography.titleLarge,
                singleLine = true,
                modifier = Modifier.fillMaxWidth().focusRequester(titleFocus),
            )
            PlainTextField(
                value = draft.content,
                onValueChange = viewModel::updateContent,
                placeholder = "메모",
                textStyle = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.fillMaxWidth(),
            )

            draft.checklist.forEach { item ->
                ChecklistLine(
                    item = item,
                    requestFocus = uiState.focusItemId == item.id,
                    onFocusHandled = viewModel::focusHandled,
                    onTextChange = { viewModel.updateChecklistText(item.id, it) },
                    onToggle = { viewModel.toggleChecklistItem(item.id) },
                    onNext = { viewModel.addChecklistItem(afterItemId = item.id) },
                    onRemove = { viewModel.removeChecklistItem(item.id) },
                )
            }
            TextButton(onClick = { viewModel.addChecklistItem() }, modifier = Modifier.padding(start = 4.dp)) {
                Icon(Icons.Outlined.Add, contentDescription = null)
                Text("체크리스트 항목", modifier = Modifier.padding(start = 4.dp))
            }
        }
    }

    if (showDatePicker) {
        DaytraceDatePickerDialog(
            initialDate = draft.linkedDate ?: uiState.today,
            onConfirm = {
                viewModel.setLinkedDate(it)
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false },
        )
    }
}

@Composable
private fun ChecklistLine(
    item: ChecklistItem,
    requestFocus: Boolean,
    onFocusHandled: () -> Unit,
    onTextChange: (String) -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onRemove: () -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(requestFocus) {
        if (requestFocus) {
            focusRequester.requestFocus()
            onFocusHandled()
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = item.checked, onCheckedChange = { onToggle() })
        PlainTextField(
            value = item.text,
            onValueChange = onTextChange,
            placeholder = "항목",
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                textDecoration = if (item.checked) TextDecoration.LineThrough else null,
                color = if (item.checked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            ),
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { onNext() }),
            modifier = Modifier.weight(1f).focusRequester(focusRequester),
        )
        IconButton(onClick = onRemove) {
            Icon(Icons.Outlined.Close, contentDescription = "항목 삭제", tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Borderless text field so the editor reads like a page, not a form. */
@Composable
private fun PlainTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    textStyle: TextStyle,
    modifier: Modifier = Modifier,
    singleLine: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(placeholder, style = textStyle) },
        textStyle = textStyle,
        singleLine = singleLine,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
        ),
        modifier = modifier,
    )
}
