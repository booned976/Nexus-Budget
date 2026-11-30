package io.github.booned976.nourish.alarms

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import io.github.booned976.nourish.MainActivity
import io.github.booned976.nourish.R
import io.github.booned976.nourish.data.Reminder
import io.github.booned976.nourish.data.ReminderType
import io.github.booned976.nourish.data.Store
import io.github.booned976.nourish.data.volume

object Notifications {
    private const val CHANNEL = "reminders"

    fun ensureChannel(context: Context) {
        val channel = NotificationChannel(CHANNEL, "Reminders", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Water and meal alarms you set in the app"
            enableVibration(true)
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    fun show(context: Context, reminder: Reminder) {
        ensureChannel(context)
        val goals = Store.state.value.goals
        val open = PendingIntent.getActivity(
            context, reminder.id,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val builder = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(reminder.text)
            .setContentText(
                when (reminder.type) {
                    ReminderType.WATER -> "Have a glass (${goals.volume(goals.glassMl)}) and tap below to log it."
                    ReminderType.MEAL -> "Tap to open Nourish and log what you ate."
                    ReminderType.OTHER -> "Tap to open Nourish."
                },
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(open)
            .setAutoCancel(true)

        if (reminder.type == ReminderType.WATER) {
            builder.addAction(0, "I drank a glass", action(context, AlarmReceiver.ACTION_DRANK, reminder.id))
        }
        builder.addAction(0, "Snooze ${AlarmScheduler.SNOOZE_MINUTES} min", action(context, AlarmReceiver.ACTION_SNOOZE, reminder.id))

        try {
            NotificationManagerCompat.from(context).notify(reminder.id, builder.build())
        } catch (_: SecurityException) {
            // Notifications are turned off; the Reminders screen tells the user how to turn them on.
        }
    }

    fun dismiss(context: Context, id: Int) = NotificationManagerCompat.from(context).cancel(id)

    private fun action(context: Context, action: String, id: Int): PendingIntent =
        PendingIntent.getBroadcast(
            context, id,
            Intent(context, AlarmReceiver::class.java).setAction(action).putExtra(AlarmScheduler.EXTRA_ID, id),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
}
