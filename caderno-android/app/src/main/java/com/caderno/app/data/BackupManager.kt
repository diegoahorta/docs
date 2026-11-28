package com.caderno.app.data

import android.content.Context
import android.net.Uri
import com.caderno.app.reminder.ReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Backup em arquivo JSON:
 *  - exportar/importar para qualquer pasta (Downloads, cartão SD, Google Drive...) pelo seletor do Android;
 *  - backups automáticos diários guardados no próprio aparelho (mantém os 10 mais recentes);
 *  - além disso, o Android inclui o banco no backup do sistema (allowBackup).
 */
object BackupManager {
    private const val FORMAT = "caderno-backup"
    private const val PREFS = "backup"
    private const val KEY_LAST = "last_backup"
    private const val DAY = 24L * 60 * 60 * 1000
    private const val KEEP = 10

    fun toJson(notebooks: List<Notebook>, notes: List<Note>): String {
        val root = JSONObject()
        root.put("format", FORMAT)
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())
        root.put("notebooks", JSONArray().apply {
            notebooks.forEach {
                put(JSONObject().apply {
                    put("id", it.id); put("name", it.name); put("color", it.color); put("createdAt", it.createdAt)
                })
            }
        })
        root.put("notes", JSONArray().apply {
            notes.forEach {
                put(JSONObject().apply {
                    put("id", it.id)
                    put("notebookId", it.notebookId ?: JSONObject.NULL)
                    put("title", it.title)
                    put("content", it.content)
                    put("kind", it.kind.name)
                    put("color", it.color)
                    put("pinned", it.pinned)
                    put("reminderAt", it.reminderAt ?: JSONObject.NULL)
                    put("createdAt", it.createdAt)
                    put("updatedAt", it.updatedAt)
                })
            }
        })
        return root.toString(2)
    }

    fun fromJson(text: String): Pair<List<Notebook>, List<Note>> {
        val root = JSONObject(text)
        require(root.optString("format") == FORMAT) { "Este arquivo não é um backup do Caderno." }
        val nbs = root.getJSONArray("notebooks").let { arr ->
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                Notebook(o.getLong("id"), o.getString("name"), o.optInt("color"), o.optLong("createdAt"))
            }
        }
        val validIds = nbs.map { it.id }.toSet()
        val notes = root.getJSONArray("notes").let { arr ->
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val nbId = if (o.isNull("notebookId")) null else o.getLong("notebookId")
                Note(
                    id = o.getLong("id"),
                    notebookId = nbId?.takeIf { it in validIds },
                    title = o.optString("title"),
                    content = o.optString("content"),
                    kind = NoteKind.from(o.optString("kind")),
                    color = o.optInt("color"),
                    pinned = o.optBoolean("pinned"),
                    reminderAt = if (o.isNull("reminderAt")) null else o.getLong("reminderAt"),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                    updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
                )
            }
        }
        return nbs to notes
    }

    private fun currentJson() = toJson(NotesRepository.notebooks.value, NotesRepository.notes.value)

    suspend fun exportTo(context: Context, uri: Uri) = withContext(Dispatchers.IO) {
        val json = currentJson()
        context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(json.toByteArray()) }
            ?: error("Não foi possível abrir o arquivo de destino.")
        markBackup(context)
    }

    suspend fun importFrom(context: Context, uri: Uri): Int {
        val text = withContext(Dispatchers.IO) {
            context.contentResolver.openInputStream(uri)?.use { it.readBytes().decodeToString() }
                ?: error("Não foi possível ler o arquivo.")
        }
        return restoreJson(context, text)
    }

    suspend fun restoreFile(context: Context, file: File): Int =
        restoreJson(context, withContext(Dispatchers.IO) { file.readText() })

    private suspend fun restoreJson(context: Context, text: String): Int {
        val (nbs, notes) = withContext(Dispatchers.Default) { fromJson(text) }
        // backup de segurança do estado atual antes de substituir
        if (NotesRepository.notes.value.isNotEmpty()) backupNow(context, "antes-restauracao")
        NotesRepository.notes.value.forEach { ReminderScheduler.cancel(context, it.id) }
        NotesRepository.replaceAll(nbs, notes)
        NotesRepository.notes.value.forEach { ReminderScheduler.schedule(context, it) }
        return notes.size
    }

    fun backupDir(context: Context): File =
        File(context.getExternalFilesDir(null) ?: context.filesDir, "backups").apply { mkdirs() }

    fun localBackups(context: Context): List<File> =
        backupDir(context).listFiles { f -> f.extension == "json" }?.sortedByDescending { it.lastModified() }
            ?: emptyList()

    suspend fun backupNow(context: Context, tag: String = "manual"): File = withContext(Dispatchers.IO) {
        val stamp = SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.US).format(Date())
        val file = File(backupDir(context), "caderno_${stamp}_$tag.json")
        file.writeText(currentJson())
        localBackups(context).drop(KEEP).forEach { it.delete() }
        markBackup(context)
        file
    }

    suspend fun autoBackupIfDue(context: Context) {
        if (NotesRepository.notes.value.isEmpty()) return
        if (System.currentTimeMillis() - lastBackup(context) >= DAY) backupNow(context, "auto")
    }

    fun lastBackup(context: Context): Long =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(KEY_LAST, 0L)

    private fun markBackup(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putLong(KEY_LAST, System.currentTimeMillis()).apply()
    }
}
