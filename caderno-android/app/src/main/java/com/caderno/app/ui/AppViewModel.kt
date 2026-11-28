package com.caderno.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.caderno.app.data.BackupManager
import com.caderno.app.data.Note
import com.caderno.app.data.NoteKind
import com.caderno.app.data.Notebook
import com.caderno.app.data.NotesRepository
import com.caderno.app.reminder.ReminderScheduler
import kotlinx.coroutines.launch

class AppViewModel(private val app: Application) : AndroidViewModel(app) {
    val notes = NotesRepository.notes
    val notebooks = NotesRepository.notebooks
    val loaded = NotesRepository.loaded

    init {
        viewModelScope.launch {
            NotesRepository.load()
            runCatching { BackupManager.autoBackupIfDue(app) }
        }
    }

    fun createNote(notebookId: Long?, kind: NoteKind, onCreated: (Long) -> Unit) {
        viewModelScope.launch {
            val note = NotesRepository.saveNote(Note(notebookId = notebookId, kind = kind))
            onCreated(note.id)
        }
    }

    fun saveNote(note: Note) {
        viewModelScope.launch {
            val saved = NotesRepository.saveNote(note)
            ReminderScheduler.schedule(app, saved)
        }
    }

    /** Chamado quando o editor é fechado: salva ou descarta rascunho vazio. */
    fun finishEditing(note: Note) {
        viewModelScope.launch {
            if (note.isBlank) {
                ReminderScheduler.cancel(app, note.id)
                NotesRepository.deleteNote(note.id)
            } else {
                ReminderScheduler.schedule(app, NotesRepository.saveNote(note))
            }
        }
    }

    fun deleteNote(note: Note) {
        viewModelScope.launch {
            ReminderScheduler.cancel(app, note.id)
            NotesRepository.deleteNote(note.id)
        }
    }

    fun restoreNote(note: Note) = saveNote(note)

    fun togglePin(note: Note) = saveNote(note.copy(pinned = !note.pinned))

    fun clearReminder(note: Note) = saveNote(note.copy(reminderAt = null))

    fun saveNotebook(nb: Notebook) {
        viewModelScope.launch { NotesRepository.saveNotebook(nb) }
    }

    fun deleteNotebook(id: Long) {
        viewModelScope.launch { NotesRepository.deleteNotebook(id) }
    }

    fun rescheduleAll() {
        viewModelScope.launch { notes.value.forEach { ReminderScheduler.schedule(app, it) } }
    }
}
