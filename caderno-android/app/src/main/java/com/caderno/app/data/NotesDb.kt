package com.caderno.app.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class NotesDb(context: Context) : SQLiteOpenHelper(context, NAME, null, VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE notebooks(
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                color INTEGER NOT NULL DEFAULT 0,
                created_at INTEGER NOT NULL)"""
        )
        db.execSQL(
            """CREATE TABLE notes(
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                notebook_id INTEGER,
                title TEXT NOT NULL,
                content TEXT NOT NULL,
                kind TEXT NOT NULL,
                color INTEGER NOT NULL DEFAULT 0,
                pinned INTEGER NOT NULL DEFAULT 0,
                reminder_at INTEGER,
                created_at INTEGER NOT NULL,
                updated_at INTEGER NOT NULL)"""
        )
        db.insert("notebooks", null, notebookValues(Notebook(name = "Meu caderno", color = 1)))
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    fun allNotebooks(): List<Notebook> =
        readableDatabase.rawQuery("SELECT * FROM notebooks ORDER BY created_at", null).use { c ->
            buildList { while (c.moveToNext()) add(c.toNotebook()) }
        }

    fun allNotes(): List<Note> =
        readableDatabase.rawQuery("SELECT * FROM notes", null).use { c ->
            buildList { while (c.moveToNext()) add(c.toNote()) }
        }

    fun note(id: Long): Note? =
        readableDatabase.rawQuery("SELECT * FROM notes WHERE id = ?", arrayOf(id.toString())).use { c ->
            if (c.moveToFirst()) c.toNote() else null
        }

    fun upsertNote(note: Note): Long {
        val values = noteValues(note)
        return if (note.id == 0L) {
            writableDatabase.insertOrThrow("notes", null, values)
        } else {
            val rows = writableDatabase.update("notes", values, "id = ?", arrayOf(note.id.toString()))
            if (rows == 0) {
                values.put("id", note.id)
                writableDatabase.insertOrThrow("notes", null, values)
            }
            note.id
        }
    }

    fun deleteNote(id: Long) {
        writableDatabase.delete("notes", "id = ?", arrayOf(id.toString()))
    }

    fun upsertNotebook(nb: Notebook): Long {
        val values = notebookValues(nb)
        return if (nb.id == 0L) {
            writableDatabase.insertOrThrow("notebooks", null, values)
        } else {
            writableDatabase.update("notebooks", values, "id = ?", arrayOf(nb.id.toString()))
            nb.id
        }
    }

    /** Exclui o caderno; as anotações dele vão para "sem caderno". */
    fun deleteNotebook(id: Long) {
        writableDatabase.transaction {
            execSQL("UPDATE notes SET notebook_id = NULL WHERE notebook_id = ?", arrayOf(id))
            delete("notebooks", "id = ?", arrayOf(id.toString()))
        }
    }

    fun replaceAll(notebooks: List<Notebook>, notes: List<Note>) {
        writableDatabase.transaction {
            delete("notes", null, null)
            delete("notebooks", null, null)
            notebooks.forEach { nb ->
                insertOrThrow("notebooks", null, notebookValues(nb).apply { if (nb.id != 0L) put("id", nb.id) })
            }
            notes.forEach { n ->
                insertOrThrow("notes", null, noteValues(n).apply { if (n.id != 0L) put("id", n.id) })
            }
        }
    }

    private inline fun SQLiteDatabase.transaction(block: SQLiteDatabase.() -> Unit) {
        beginTransaction()
        try {
            block()
            setTransactionSuccessful()
        } finally {
            endTransaction()
        }
    }

    private fun notebookValues(nb: Notebook) = ContentValues().apply {
        put("name", nb.name)
        put("color", nb.color)
        put("created_at", nb.createdAt)
    }

    private fun noteValues(n: Note) = ContentValues().apply {
        if (n.notebookId == null) putNull("notebook_id") else put("notebook_id", n.notebookId)
        put("title", n.title)
        put("content", n.content)
        put("kind", n.kind.name)
        put("color", n.color)
        put("pinned", if (n.pinned) 1 else 0)
        if (n.reminderAt == null) putNull("reminder_at") else put("reminder_at", n.reminderAt)
        put("created_at", n.createdAt)
        put("updated_at", n.updatedAt)
    }

    private fun Cursor.long(col: String) = getLong(getColumnIndexOrThrow(col))
    private fun Cursor.longOrNull(col: String): Long? =
        getColumnIndexOrThrow(col).let { if (isNull(it)) null else getLong(it) }
    private fun Cursor.str(col: String) = getString(getColumnIndexOrThrow(col)) ?: ""
    private fun Cursor.int(col: String) = getInt(getColumnIndexOrThrow(col))

    private fun Cursor.toNotebook() = Notebook(
        id = long("id"), name = str("name"), color = int("color"), createdAt = long("created_at"),
    )

    private fun Cursor.toNote() = Note(
        id = long("id"),
        notebookId = longOrNull("notebook_id"),
        title = str("title"),
        content = str("content"),
        kind = NoteKind.from(str("kind")),
        color = int("color"),
        pinned = int("pinned") == 1,
        reminderAt = longOrNull("reminder_at"),
        createdAt = long("created_at"),
        updatedAt = long("updated_at"),
    )

    companion object {
        const val NAME = "caderno.db"
        const val VERSION = 1
    }
}
