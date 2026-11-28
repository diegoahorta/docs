package com.caderno.app.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.caderno.app.data.Note
import com.caderno.app.data.NotesRepository

object ReminderScheduler {
    const val EXTRA_NOTE_ID = "note_id"

    fun canScheduleExact(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        return context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
    }

    fun schedule(context: Context, note: Note) {
        val at = note.reminderAt
        if (at == null || at <= System.currentTimeMillis()) {
            cancel(context, note.id)
            return
        }
        val am = context.getSystemService(AlarmManager::class.java)
        val pi = pendingIntent(context, note.id)
        if (canScheduleExact(context)) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        }
    }

    fun cancel(context: Context, noteId: Long) {
        context.getSystemService(AlarmManager::class.java).cancel(pendingIntent(context, noteId))
    }

    fun rescheduleAll(context: Context) {
        NotesRepository.init(context)
        NotesRepository.allNotesSync().forEach { schedule(context, it) }
    }

    private fun pendingIntent(context: Context, noteId: Long): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            noteId.toInt(),
            Intent(context, ReminderReceiver::class.java).putExtra(EXTRA_NOTE_ID, noteId),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
}
