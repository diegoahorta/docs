package com.caderno.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import com.caderno.app.reminder.ReminderScheduler
import com.caderno.app.ui.CadernoNavHost
import com.caderno.app.ui.theme.CadernoTheme

class MainActivity : ComponentActivity() {
    private val noteToOpen = mutableStateOf<Long?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) noteToOpen.value = intent.noteId()
        setContent {
            CadernoTheme {
                CadernoNavHost(
                    noteToOpen = noteToOpen.value,
                    onNoteOpened = { noteToOpen.value = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.noteId()?.let { noteToOpen.value = it }
    }

    private fun Intent.noteId(): Long? =
        getLongExtra(ReminderScheduler.EXTRA_NOTE_ID, -1L).takeIf { it > 0 }
}
