package io.github.thiagocardoso13.elchetrains

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import java.time.Instant

/** Stores the reminder and keeps its alarm in step with it. */
class Reminders(private val context: Context) {
    private val preferences = context.getSharedPreferences("reminder", Context.MODE_PRIVATE)
    private val alarms = context.getSystemService(AlarmManager::class.java)

    var current: Reminder?
        get() = preferences.getString(KEY, null)?.let(Reminder::decode)
        private set(reminder) = preferences.edit().putString(KEY, reminder?.encode()).apply()

    /** Without this permission Android may deliver the notice several minutes late. */
    val canBeExact: Boolean
        get() = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()

    fun set(reminder: Reminder) {
        current = reminder
        refresh()
    }

    fun cancel() {
        current = null
        alarms.cancel(alarmIntent())
    }

    /** Brings the alarm up to date; also needed after a restart, which clears all alarms. */
    fun refresh(now: Instant = Instant.now()) {
        val reminder = current ?: return
        when (reminder.actionAt(now)) {
            Reminder.Action.WAIT -> schedule(reminder.fireAt.toEpochMilli())
            Reminder.Action.NOTIFY -> {
                notify(reminder)
                cancel()
            }
            Reminder.Action.DROP -> cancel()
        }
    }

    private fun schedule(at: Long) {
        if (canBeExact) {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, alarmIntent())
        } else {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, alarmIntent())
        }
    }

    private fun alarmIntent() = PendingIntent.getBroadcast(
        context, 0, Intent(context, ReminderReceiver::class.java), PendingIntent.FLAG_IMMUTABLE,
    )

    private fun notify(reminder: Reminder) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL, context.getString(R.string.reminder_channel), NotificationManager.IMPORTANCE_HIGH,
            ),
        )
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        val text = context.getString(
            R.string.reminder_text,
            clock(reminder.departure.atZone(MADRID)),
            reminder.route.from.displayName,
            reminder.route.to.displayName,
        )
        manager.notify(
            1,
            Notification.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_train)
                .setContentTitle(context.getString(R.string.reminder_title))
                .setContentText(text)
                .setStyle(Notification.BigTextStyle().bigText(text))
                .setContentIntent(open)
                .setAutoCancel(true)
                .build(),
        )
    }

    private companion object {
        const val KEY = "current"
        const val CHANNEL = "leave"
    }
}

/**
 * Receives the alarm and the system events after which it has to be set again (restart, app
 * update, exact alarms allowed). In every case the stored reminder says what to do.
 */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = Reminders(context).refresh()
}
