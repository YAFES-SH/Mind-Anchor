package com.example

import android.app.Application
import com.example.data.AppDatabase
import com.example.data.Prefs
import com.example.data.RecallRepository
import com.example.notifications.ReminderScheduler
import com.example.security.PinStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class RecallApplication : Application() {
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var database: AppDatabase
        private set
    lateinit var prefs: Prefs
        private set
    lateinit var pinStore: PinStore
        private set
    lateinit var repository: RecallRepository
        private set

    override fun onCreate() {
        super.onCreate()
        database = AppDatabase.getInstance(this)
        prefs = Prefs(this)
        pinStore = PinStore(this)
        repository = RecallRepository(
            db = database,
            deckDao = database.deckDao(),
            cardDao = database.cardDao(),
            reviewLogDao = database.reviewLogDao(),
            prefs = prefs
        )

        applicationScope.launch {
            ReminderScheduler.ensureChannel(this@RecallApplication)
            repository.seedWelcomeDeckIfNeeded()
        }
    }
}
