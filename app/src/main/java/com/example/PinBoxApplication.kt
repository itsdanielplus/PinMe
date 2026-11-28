package com.example

import android.app.Application
import com.example.data.AppDatabase
import com.example.data.MessageRepository
import com.example.data.PreferencesRepository
import com.example.notification.PriorityNotificationManager

class AppContainer(application: Application) {
    val database: AppDatabase = AppDatabase.getInstance(application)
    val preferencesRepository: PreferencesRepository = PreferencesRepository(application)
    val priorityNotificationManager: PriorityNotificationManager =
        PriorityNotificationManager(application)
    val messageRepository: MessageRepository = MessageRepository(
        messageDao = database.messageDao(),
        preferencesRepository = preferencesRepository,
        notificationManager = priorityNotificationManager
    )
}

class PinBoxApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
