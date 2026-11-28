package com.caderno.app

import android.app.Application
import com.caderno.app.data.NotesRepository
import com.caderno.app.reminder.ReminderReceiver

class CadernoApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        NotesRepository.init(this)
        ReminderReceiver.createChannel(this)
    }
}
