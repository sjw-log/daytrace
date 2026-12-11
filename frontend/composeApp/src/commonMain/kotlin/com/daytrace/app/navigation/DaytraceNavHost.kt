package com.daytrace.app.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.daytrace.app.ui.calendar.CalendarScreen
import com.daytrace.app.ui.habits.HabitsScreen
import com.daytrace.app.ui.notes.NoteEditorScreen
import com.daytrace.app.ui.notes.NotesScreen
import com.daytrace.app.ui.settings.SettingsScreen
import com.daytrace.app.ui.tasks.TasksScreen
import com.daytrace.app.ui.today.TodayScreen

@Composable
fun DaytraceNavHost(navController: NavHostController = rememberNavController()) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val showBottomBar = TopLevelDestination.entries.any { currentDestination.isOn(it) }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                DaytraceBottomBar(
                    currentDestination = currentDestination,
                    onSelect = { navController.navigateToTopLevel(it) },
                )
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = TodayRoute,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable<TodayRoute> { entry ->
                val deletedNoteId by entry.deletedNoteIdState()
                TodayScreen(
                    onOpenSettings = { navController.navigate(SettingsRoute) },
                    onOpenNote = { navController.navigate(NoteEditorRoute(it)) },
                    deletedNoteId = deletedNoteId,
                    onDeletedNoteShown = { entry.savedStateHandle[DELETED_NOTE_ID_KEY] = null },
                )
            }
            composable<CalendarRoute> { entry ->
                val deletedNoteId by entry.deletedNoteIdState()
                CalendarScreen(
                    onOpenNote = { navController.navigate(NoteEditorRoute(it)) },
                    deletedNoteId = deletedNoteId,
                    onDeletedNoteShown = { entry.savedStateHandle[DELETED_NOTE_ID_KEY] = null },
                )
            }
            composable<TasksRoute> { TasksScreen(onOpenNote = { navController.navigate(NoteEditorRoute(it)) }) }
            composable<HabitsRoute> { HabitsScreen(onOpenNote = { navController.navigate(NoteEditorRoute(it)) }) }
            composable<NotesRoute> { entry ->
                val deletedNoteId by entry.deletedNoteIdState()
                NotesScreen(
                    onOpenNote = { navController.navigate(NoteEditorRoute(it)) },
                    deletedNoteId = deletedNoteId,
                    onDeletedNoteShown = { entry.savedStateHandle[DELETED_NOTE_ID_KEY] = null },
                )
            }
            composable<NoteEditorRoute> { entry ->
                NoteEditorScreen(
                    noteId = entry.toRoute<NoteEditorRoute>().noteId,
                    onClose = { navController.popBackStack() },
                    onDeleted = { deletedId ->
                        // Hand the id to the screen we return to, so it can offer undo.
                        navController.previousBackStackEntry?.savedStateHandle?.set(DELETED_NOTE_ID_KEY, deletedId)
                        navController.popBackStack()
                    },
                )
            }
            composable<SettingsRoute> {
                SettingsScreen(onBack = { navController.popBackStack() })
            }
        }
    }
}

private const val DELETED_NOTE_ID_KEY = "deletedNoteId"

@Composable
private fun NavBackStackEntry.deletedNoteIdState() =
    savedStateHandle.getStateFlow<String?>(DELETED_NOTE_ID_KEY, null).collectAsState()

@Composable
private fun DaytraceBottomBar(
    currentDestination: NavDestination?,
    onSelect: (TopLevelDestination) -> Unit,
) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
        TopLevelDestination.entries.forEach { destination ->
            NavigationBarItem(
                selected = currentDestination.isOn(destination),
                onClick = { onSelect(destination) },
                icon = { Icon(destination.icon, contentDescription = null) },
                label = { Text(destination.label) },
                colors = NavigationBarItemDefaults.colors(
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                ),
            )
        }
    }
}

private fun NavDestination?.isOn(destination: TopLevelDestination): Boolean =
    this?.hierarchy?.any { it.hasRoute(destination.route::class) } == true

private fun NavHostController.navigateToTopLevel(destination: TopLevelDestination) {
    navigate(destination.route) {
        // Keep one copy of each tab and restore its state when coming back.
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
