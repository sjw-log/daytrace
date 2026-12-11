package com.daytrace.app.ui.quickadd

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.daytrace.app.domain.model.EventInput
import com.daytrace.app.domain.model.TaskInput
import com.daytrace.app.ui.events.EventEditorSheet
import com.daytrace.app.ui.tasks.TaskEditorSheet
import org.koin.compose.viewmodel.koinViewModel

/** After "자세히": which full editor is open, prefilled from the quick-add form. */
private sealed interface DetailEditor {
    data class ForTask(val input: TaskInput) : DetailEditor
    data class ForEvent(val input: EventInput) : DetailEditor
}

/**
 * The `+` button every tab places in its Scaffold (PLAN.md §1.3). [defaults] is read when the
 * button is pressed, so it can follow the screen's current state (e.g. the selected task list).
 */
@Composable
fun QuickAddButton(
    defaults: () -> QuickAddDefaults,
    onSaved: (message: String) -> Unit,
    onOpenNote: (noteId: String?) -> Unit,
    viewModel: QuickAddViewModel = koinViewModel(),
) {
    var form by remember { mutableStateOf<QuickAddForm?>(null) }
    var detail by remember { mutableStateOf<DetailEditor?>(null) }

    // Capturing is the app's main action, so the button uses the solid accent (DESIGN_SYSTEM.md, D35).
    FloatingActionButton(
        onClick = { form = viewModel.newForm(defaults()) },
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
    ) {
        Icon(Icons.Outlined.Add, contentDescription = "빠른 추가")
    }

    val today = viewModel.today()
    form?.let { current ->
        QuickAddSheet(
            initialForm = current,
            today = today,
            defaultEventTime = viewModel.defaultEventTime(),
            onSave = viewModel::save,
            onSaved = onSaved,
            onOpenDetails = { typed ->
                form = null
                when (typed.type) {
                    QuickAddType.TASK -> detail = DetailEditor.ForTask(typed.toTaskInput())
                    QuickAddType.EVENT -> detail = DetailEditor.ForEvent(typed.toEventInput())
                    QuickAddType.NOTE -> viewModel.saveNoteForEditing(typed, onOpenNote)
                }
            },
            onDismiss = { form = null },
        )
    }

    when (val editor = detail) {
        is DetailEditor.ForTask -> TaskEditorSheet(
            task = null,
            defaultDate = editor.input.dueDate,
            today = today,
            onSave = { input -> viewModel.saveTask(input).also { if (it.isEmpty()) onSaved("할 일을 추가했어요") } },
            onDelete = null,
            onDismiss = { detail = null },
            initial = editor.input,
        )
        is DetailEditor.ForEvent -> EventEditorSheet(
            event = null,
            defaultDate = editor.input.eventDate ?: today,
            defaultStartTime = editor.input.startTime ?: viewModel.defaultEventTime(),
            today = today,
            onSave = { input -> viewModel.saveEvent(input).also { if (it.isEmpty()) onSaved("일정을 추가했어요") } },
            onDelete = null,
            onDismiss = { detail = null },
            initial = editor.input,
        )
        null -> Unit
    }
}
