package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Calendar
import java.util.Date

object ReminderScheduler {
    const val CHANNEL_ID = "mind_anchor_card_reminders"
    private const val EXTRA_CARD_ID = "extra_card_id"
    @Volatile
    private var channelEnsured = false
    private val localCalendar = object : ThreadLocal<Calendar>() {
        override fun initialValue(): Calendar = Calendar.getInstance()
    }

    fun ensureChannel(context: Context) {
        if (channelEnsured) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notification_channel_desc)
                enableVibration(true)
            }
            manager.createNotificationChannel(channel)
        }
        channelEnsured = true
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    /**
     * Converts a Material 3 DatePicker UTC midnight millis value to the same calendar day
     * at local midnight so dates never shift across timezones.
     */
    fun utcPickerMillisToLocalDayMillis(utcMillis: Long): Long {
        val utcCal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = utcMillis
        }
        val localCal = Calendar.getInstance().apply {
            clear()
            set(
                utcCal.get(Calendar.YEAR),
                utcCal.get(Calendar.MONTH),
                utcCal.get(Calendar.DAY_OF_MONTH),
                0,
                0,
                0
            )
            set(Calendar.MILLISECOND, 0)
        }
        return localCal.timeInMillis
    }

    /**
     * Converts a local day millis value to UTC midnight millis for Material 3 DatePicker initial state.
     */
    fun localDayMillisToUtcPickerMillis(localDayMillis: Long): Long {
        val localCal = Calendar.getInstance().apply {
            timeInMillis = if (localDayMillis > 0L) localDayMillis else System.currentTimeMillis()
        }
        val utcCal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(
                localCal.get(Calendar.YEAR),
                localCal.get(Calendar.MONTH),
                localCal.get(Calendar.DAY_OF_MONTH),
                0,
                0,
                0
            )
            set(Calendar.MILLISECOND, 0)
        }
        return utcCal.timeInMillis
    }

    /**
     * Computes the next epoch timestamp for the given local hour, minute, optional start/target date,
     * and repeat mode strictly after [nowMs]. Returns -1L if a one-time reminder is already in the past.
     */
    fun computeNextTriggerMillis(
        hour: Int,
        minute: Int,
        dateMillis: Long = 0L,
        repeatDaily: Boolean = true,
        nowMs: Long = System.currentTimeMillis()
    ): Long {
        val cal = Calendar.getInstance().apply {
            if (dateMillis > 0L) {
                timeInMillis = dateMillis
            } else {
                timeInMillis = nowMs
            }
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= nowMs) {
            if (!repeatDaily && dateMillis > 0L) {
                return -1L
            }
            if (repeatDaily && dateMillis > 0L) {
                val nowCal = Calendar.getInstance().apply { timeInMillis = nowMs }
                cal.set(
                    nowCal.get(Calendar.YEAR),
                    nowCal.get(Calendar.MONTH),
                    nowCal.get(Calendar.DAY_OF_MONTH)
                )
            }
            if (cal.timeInMillis <= nowMs) {
                cal.add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        return cal.timeInMillis
    }

    fun scheduleCardReminder(
        context: Context,
        cardId: Long,
        hour: Int,
        minute: Int,
        dateMillis: Long = 0L,
        repeatDaily: Boolean = true
    ): Long {
        ensureChannel(context)
        val triggerAt = computeNextTriggerMillis(hour, minute, dateMillis, repeatDaily)
        if (triggerAt <= 0L) {
            cancelCardReminder(context, cardId)
            return -1L
        }
        try {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val pendingIntent = buildCardPendingIntent(context, cardId)
            alarmManager.cancel(pendingIntent)
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        } catch (_: SecurityException) {
        } catch (_: IllegalStateException) {
        } catch (_: Throwable) {
        }
        return triggerAt
    }

    fun cancelCardReminder(context: Context, cardId: Long) {
        try {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val pendingIntent = buildCardPendingIntent(context, cardId)
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        } catch (_: Throwable) {
        }
    }

    suspend fun rescheduleAllCardReminders(context: Context) {
        val db = AppDatabase.getInstance(context)
        val cards = db.cardDao().getCardsWithReminders()
        for (card in cards) {
            val scheduled = scheduleCardReminder(
                context,
                card.id,
                card.reminderHour,
                card.reminderMinute,
                card.reminderDateMillis,
                card.reminderRepeatDaily
            )
            if (scheduled <= 0L && !card.reminderRepeatDaily) {
                db.cardDao().setReminderEnabled(card.id, false)
            }
        }
    }

    fun formatTime(hour: Int, minute: Int): String {
        val cal = localCalendar.get() ?: Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
        cal.set(Calendar.MINUTE, minute.coerceIn(0, 59))
        return DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(cal.timeInMillis))
    }

    fun formatDateShort(dateMillis: Long): String {
        if (dateMillis <= 0L) return "Today"
        val today = Calendar.getInstance()
        val target = Calendar.getInstance().apply { timeInMillis = dateMillis }
        if (today.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
            today.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR)
        ) {
            return "Today"
        }
        val tomorrow = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1) }
        if (tomorrow.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
            tomorrow.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR)
        ) {
            return "Tomorrow"
        }
        return DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(dateMillis))
    }

    fun formatReminderSummary(
        hour: Int,
        minute: Int,
        dateMillis: Long,
        repeatDaily: Boolean
    ): String {
        val timeText = formatTime(hour, minute)
        return if (repeatDaily) {
            if (dateMillis > 0L && formatDateShort(dateMillis) != "Today") {
                "Daily from ${formatDateShort(dateMillis)} · $timeText"
            } else {
                "Daily · $timeText"
            }
        } else {
            val dateText = formatDateShort(dateMillis)
            "Once · $dateText, $timeText"
        }
    }

    fun postCardNotification(context: Context, cardId: Long, front: String, deckName: String) {
        if (!hasNotificationPermission(context)) return
        ensureChannel(context)

        val title = if (deckName.isNotBlank()) "Revise · $deckName" else "Time to revise"
        val body = front.trim().ifBlank { "Tap to review your flashcard." }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_anchor)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(buildOpenAppIntent(context, cardId))
            .build()

        try {
            NotificationManagerCompat.from(context).notify(cardRequestCode(cardId), notification)
        } catch (_: SecurityException) {
        }
    }

    private fun cardRequestCode(cardId: Long): Int {
        return (cardId xor (cardId ushr 32)).toInt().let { if (it == 0) 10001 else it }
    }

    private fun buildCardPendingIntent(context: Context, cardId: Long): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_CARD_ID, cardId)
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getBroadcast(context, cardRequestCode(cardId), intent, flags)
    }

    private fun buildOpenAppIntent(context: Context, cardId: Long): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_CARD_ID, cardId)
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getActivity(context, cardRequestCode(cardId), intent, flags)
    }

    fun getExtraCardId(intent: Intent): Long = intent.getLongExtra(EXTRA_CARD_ID, -1L)
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val appContext = context.applicationContext
        val cardId = ReminderScheduler.getExtraCardId(intent)
        if (cardId <= 0L) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = AppDatabase.getInstance(appContext)
                val card = db.cardDao().getById(cardId) ?: return@launch
                if (!card.reminderEnabled) return@launch

                val deckName = db.deckDao().getById(card.deckId)?.name.orEmpty()
                ReminderScheduler.postCardNotification(appContext, card.id, card.front, deckName)

                if (card.reminderRepeatDaily) {
                    // Re-arm this card's daily local alarm for tomorrow
                    ReminderScheduler.scheduleCardReminder(
                        appContext,
                        card.id,
                        card.reminderHour,
                        card.reminderMinute,
                        dateMillis = 0L,
                        repeatDaily = true
                    )
                } else {
                    // One-time reminder finished: turn it off
                    db.cardDao().setReminderEnabled(card.id, false)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class ReminderBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED
        ) {
            val appContext = context.applicationContext
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    ReminderScheduler.rescheduleAllCardReminders(appContext)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
