package io.github.booned976.nourish.alarms

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import io.github.booned976.nourish.data.Reminder
import io.github.booned976.nourish.data.Store
import java.time.ZonedDateTime

object AlarmScheduler {
    const val ACTION_FIRE = "io.github.booned976.nourish.FIRE"
    const val EXTRA_ID = "reminder_id"
    const val EXTRA_SNOOZED = "snoozed"
    const val SNOOZE_MINUTES = 10L
    private const val SNOOZE_OFFSET = 1_000_000

    /** Saves a reminder and sets (or clears) its alarm. */
    fun save(context: Context, reminder: Reminder) {
        Store.upsertReminder(reminder)
        schedule(context, reminder)
    }

    fun delete(context: Context, id: Int) {
        cancel(context, id)
        Store.deleteReminder(id)
    }

    /** Sets the next daily alarm for [reminder], or cancels it if the reminder is switched off. */
    fun schedule(context: Context, reminder: Reminder) {
        val am = context.getSystemService(AlarmManager::class.java)
        am.cancel(pending(context, reminder.id, snoozed = false))
        if (!reminder.enabled) {
            cancel(context, reminder.id)
            return
        }
        val at = nextTrigger(reminder.hour, reminder.minute, ZonedDateTime.now())
        setAlarm(context, at.toInstant().toEpochMilli(), pending(context, reminder.id, snoozed = false))
    }

    fun snooze(context: Context, id: Int) {
        val at = System.currentTimeMillis() + SNOOZE_MINUTES * 60_000
        setAlarm(context, at, pending(context, id, snoozed = true))
    }

    fun rescheduleAll(context: Context) {
        Store.state.value.reminders.forEach { schedule(context, it) }
    }

    private fun cancel(context: Context, id: Int) {
        val am = context.getSystemService(AlarmManager::class.java)
        am.cancel(pending(context, id, snoozed = false))
        am.cancel(pending(context, id, snoozed = true))
    }

    private fun setAlarm(context: Context, atMillis: Long, pi: PendingIntent) {
        val am = context.getSystemService(AlarmManager::class.java)
        val exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
        try {
            if (exact) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pi)
            }
        } catch (_: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pi)
        }
    }

    private fun pending(context: Context, id: Int, snoozed: Boolean): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java)
            .setAction(ACTION_FIRE)
            .putExtra(EXTRA_ID, id)
            .putExtra(EXTRA_SNOOZED, snoozed)
        return PendingIntent.getBroadcast(
            context,
            if (snoozed) id + SNOOZE_OFFSET else id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
