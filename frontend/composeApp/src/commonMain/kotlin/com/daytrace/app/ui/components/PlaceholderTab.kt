package com.daytrace.app.ui.components

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import com.daytrace.app.ui.quickadd.QuickAddButton
import com.daytrace.app.ui.quickadd.QuickAddDefaults
import kotlinx.coroutines.launch

/**
 * A tab whose own content arrives in Phase 3 (Calendar, Habits). It already offers the shared
 * quick add so `+` works on every tab (PLAN.md §1.3).
 */
@Composable
fun PlaceholderTab(
    title: String,
    emptyMessage: String,
    quickAddDefaults: () -> QuickAddDefaults,
    onOpenNote: (noteId: String?) -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    Scaffold(
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            QuickAddButton(
                defaults = quickAddDefaults,
                onSaved = { message -> scope.launch { snackbarHostState.showSnackbar(message) } },
                onOpenNote = onOpenNote,
            )
        },
    ) { innerPadding ->
        ScreenScaffold(title = title, modifier = Modifier.padding(innerPadding)) {
            EmptyState(emptyMessage)
        }
    }
}
