package com.daytrace.app.ui.notes

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.ui.graphics.Color
import com.daytrace.app.ui.theme.DaytraceTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.daytrace.app.ui.components.EmptyState
import com.daytrace.app.ui.components.NoteRow
import com.daytrace.app.ui.components.ScreenScaffold
import com.daytrace.app.ui.quickadd.QuickAddButton
import com.daytrace.app.ui.quickadd.QuickAddDefaults
import com.daytrace.app.ui.quickadd.QuickAddType
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

/**
 * Notes tab: search, pinned notes first. [deletedNoteId] is set when the editor just deleted a note,
 * so this screen can offer undo.
 */
@Composable
fun NotesScreen(
    onOpenNote: (noteId: String?) -> Unit,
    deletedNoteId: String?,
    onDeletedNoteShown: () -> Unit,
    viewModel: NotesViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(deletedNoteId) {
        val id = deletedNoteId ?: return@LaunchedEffect
        onDeletedNoteShown()
        val result = snackbarHostState.showSnackbar("메모를 삭제했어요", "실행 취소", duration = SnackbarDuration.Short)
        if (result == SnackbarResult.ActionPerformed) viewModel.restore(id)
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            QuickAddButton(
                defaults = { QuickAddDefaults(QuickAddType.NOTE, date = null) },
                onSaved = { message -> scope.launch { snackbarHostState.showSnackbar(message) } },
                onOpenNote = onOpenNote,
            )
        },
    ) { innerPadding ->
        ScreenScaffold(title = "메모", modifier = Modifier.padding(innerPadding)) {
            val today = uiState.today
            if (uiState.hasAnyNotes) {
                // Borderless pill on a quiet tint: lighter than an outlined box (DESIGN_SYSTEM.md, D35).
                TextField(
                    value = uiState.query,
                    onValueChange = viewModel::updateQuery,
                    placeholder = { Text("메모 검색") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = if (uiState.query.isNotEmpty()) {
                        {
                            IconButton(onClick = { viewModel.updateQuery("") }) {
                                Icon(Icons.Outlined.Close, contentDescription = "검색어 지우기")
                            }
                        }
                    } else {
                        null
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(percent = 50),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = DaytraceTheme.stateColors.divider,
                        unfocusedContainerColor = DaytraceTheme.stateColors.divider,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                    ),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                )
            }
            when {
                uiState.isLoading || today == null -> Unit
                !uiState.hasAnyNotes -> EmptyState("작성한 메모가 아직 없어요\n+ 버튼으로 첫 메모를 남겨 보세요")
                uiState.notes.isEmpty() -> EmptyState("'${uiState.query.trim()}'에 맞는 메모가 없어요")
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 88.dp),
                ) {
                    items(uiState.notes, key = { it.id }) { note ->
                        NoteRow(note = note, today = today, onClick = { onOpenNote(note.id) })
                    }
                }
            }
        }
    }
}
