package com.caderno.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.caderno.app.ui.screens.BackupScreen
import com.caderno.app.ui.screens.EditorScreen
import com.caderno.app.ui.screens.HomeScreen
import com.caderno.app.ui.screens.RemindersScreen

@Composable
fun CadernoNavHost(noteToOpen: Long?, onNoteOpened: () -> Unit) {
    val nav = rememberNavController()
    val vm: AppViewModel = viewModel()

    LaunchedEffect(noteToOpen) {
        if (noteToOpen != null) {
            nav.navigate("editor/$noteToOpen") { launchSingleTop = true }
            onNoteOpened()
        }
    }

    NavHost(navController = nav, startDestination = "home") {
        composable("home") {
            HomeScreen(
                vm = vm,
                onOpenNote = { nav.navigate("editor/$it") },
                onOpenReminders = { nav.navigate("reminders") },
                onOpenBackup = { nav.navigate("backup") },
            )
        }
        composable(
            "editor/{id}",
            arguments = listOf(navArgument("id") { type = NavType.LongType }),
        ) { entry ->
            EditorScreen(
                vm = vm,
                noteId = entry.arguments?.getLong("id") ?: 0L,
                onBack = { nav.popBackStack() },
            )
        }
        composable("reminders") {
            RemindersScreen(
                vm = vm,
                onOpenNote = { nav.navigate("editor/$it") },
                onBack = { nav.popBackStack() },
            )
        }
        composable("backup") {
            BackupScreen(vm = vm, onBack = { nav.popBackStack() })
        }
    }
}
