package com.caderno.app.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Fonte única dos dados do app. Tudo fica no SQLite do aparelho (100% offline). */
object NotesRepository {
    private lateinit var db: NotesDb
    private val mutex = Mutex()

    private val _notes = MutableStateFlow<List<Note>>(emptyList())
    val notes: StateFlow<List<Note>> = _notes.asStateFlow()

    private val _notebooks = MutableStateFlow<List<Notebook>>(emptyList())
    val notebooks: StateFlow<List<Notebook>> = _notebooks.asStateFlow()

    private val _loaded = MutableStateFlow(false)
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()

    fun init(context: Context) {
        if (!::db.isInitialized) db = NotesDb(context.applicationContext)
    }

    private fun reload() {
        _notebooks.value = db.allNotebooks()
        _notes.value = db.allNotes()
        _loaded.value = true
    }

    private suspend fun <T> io(block: () -> T): T = withContext(Dispatchers.IO) {
        mutex.withLock { block().also { reload() } }
    }

    suspend fun load() = io {
        // remove rascunhos vazios que possam ter ficado para trás
        db.allNotes().filter { it.isBlank }.forEach { db.deleteNote(it.id) }
    }

    suspend fun saveNote(note: Note): Note = io { note.copy(id = db.upsertNote(note)) }

    suspend fun deleteNote(id: Long) = io { db.deleteNote(id) }

    suspend fun saveNotebook(nb: Notebook): Notebook = io { nb.copy(id = db.upsertNotebook(nb)) }

    suspend fun deleteNotebook(id: Long) = io { db.deleteNotebook(id) }

    suspend fun replaceAll(notebooks: List<Notebook>, notes: List<Note>) = io { db.replaceAll(notebooks, notes) }

    // Acesso síncrono para BroadcastReceivers (lembretes / reinicialização)
    fun noteSync(id: Long): Note? = db.note(id)
    fun allNotesSync(): List<Note> = db.allNotes()
    fun allNotebooksSync(): List<Notebook> = db.allNotebooks()
}
