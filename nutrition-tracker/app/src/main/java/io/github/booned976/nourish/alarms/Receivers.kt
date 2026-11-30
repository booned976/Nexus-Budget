package io.github.booned976.nourish.alarms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import io.github.booned976.nourish.data.Store
import java.time.LocalDate

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Store.init(context)
        val id = intent.getIntExtra(AlarmScheduler.EXTRA_ID, -1)
        val reminder = Store.state.value.reminders.firstOrNull { it.id == id } ?: return
        when (intent.action) {
            AlarmScheduler.ACTION_FIRE -> {
                if (!reminder.enabled) return
                Notifications.show(context, reminder)
                // A snoozed alarm is a one-off; the daily alarm is already set for tomorrow.
                if (!intent.getBooleanExtra(AlarmScheduler.EXTRA_SNOOZED, false)) {
                    AlarmScheduler.schedule(context, reminder)
                }
            }
            ACTION_DRANK -> {
                Store.addWater(LocalDate.now(), Store.state.value.goals.glassMl)
                Notifications.dismiss(context, id)
            }
            ACTION_SNOOZE -> {
                AlarmScheduler.snooze(context, id)
                Notifications.dismiss(context, id)
            }
        }
    }

    companion object {
        const val ACTION_DRANK = "io.github.booned976.nourish.DRANK"
        const val ACTION_SNOOZE = "io.github.booned976.nourish.SNOOZE"
    }
}

/** Alarms are cleared when the phone restarts or the clock changes, so set them again. */
class RescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Store.init(context)
        AlarmScheduler.rescheduleAll(context)
    }
}
