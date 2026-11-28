package com.caderno.app.data

enum class NoteKind(val label: String, val plural: String) {
    NOTE("Anotação", "Anotações"),
    TEXT("Texto", "Textos"),
    REMINDER("Lembrete", "Lembretes");

    companion object {
        fun from(name: String?): NoteKind = entries.firstOrNull { it.name == name } ?: NOTE
    }
}

data class Notebook(
    val id: Long = 0,
    val name: String,
    val color: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
)

data class Note(
    val id: Long = 0,
    val notebookId: Long? = null,
    val title: String = "",
    val content: String = "",
    val kind: NoteKind = NoteKind.NOTE,
    val color: Int = 0,
    val pinned: Boolean = false,
    val reminderAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
) {
    val isBlank: Boolean get() = title.isBlank() && content.isBlank() && reminderAt == null
}
