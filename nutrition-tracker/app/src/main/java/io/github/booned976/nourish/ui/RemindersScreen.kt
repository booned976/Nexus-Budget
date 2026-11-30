package io.github.booned976.nourish.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.booned976.nourish.alarms.AlarmScheduler
import io.github.booned976.nourish.data.AppState
import io.github.booned976.nourish.data.Reminder
import io.github.booned976.nourish.data.ReminderType
import io.github.booned976.nourish.data.Store
import java.util.Calendar

@Composable
fun RemindersScreen(state: AppState) {
    val context = LocalContext.current
    var notificationsOn by remember { mutableStateOf(NotificationManagerCompat.from(context).areNotificationsEnabled()) }
    LifecycleResumeEffect(Unit) {
        notificationsOn = NotificationManagerCompat.from(context).areNotificationsEnabled()
        onPauseOrDispose { }
    }
    var asked by remember { mutableStateOf(false) }
    val askPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notificationsOn = granted
        asked = true
    }
    fun ensureNotifications() {
        if (notificationsOn) return
        // Android stops showing the permission prompt after it's been declined, so go to Settings then.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !asked) {
            askPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            openNotificationSettings(context)
        }
    }

    var editing by remember { mutableStateOf<Reminder?>(null) }
    var adding by remember { mutableStateOf(false) }

    fun save(r: Reminder) {
        AlarmScheduler.save(context, r)
        ensureNotifications()
    }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text("Reminders", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(
                    "Alarms that go off every day to remind you to drink or eat.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (!notificationsOn && state.reminders.isNotEmpty()) {
                item { NotificationsOffCard(onFix = { ensureNotifications() }) }
            }
            if (state.reminders.isEmpty()) {
                item {
                    QuickSetup(
                        onWater = {
                            listOf(8, 10, 12, 14, 16, 18, 20).forEach { h ->
                                AlarmScheduler.save(context, Reminder(Store.newReminderId(), h, 0, ReminderType.WATER, ""))
                            }
                            ensureNotifications()
                        },
                        onMeals = {
                            listOf(8 to 0, 12 to 30, 18 to 30).forEach { (h, m) ->
                                AlarmScheduler.save(context, Reminder(Store.newReminderId(), h, m, ReminderType.MEAL, ""))
                            }
                            ensureNotifications()
                        },
                    )
                }
            }
            items(state.reminders, key = { it.id }) { r ->
                ReminderRow(
                    reminder = r,
                    onClick = { editing = r },
                    onToggle = { on ->
                        AlarmScheduler.save(context, r.copy(enabled = on))
                        if (on) ensureNotifications()
                    },
                    onDelete = { AlarmScheduler.delete(context, r.id) },
                )
            }
        }
        ExtendedFloatingActionButton(
            onClick = { adding = true },
            icon = { Icon(Icons.Filled.Add, contentDescription = null) },
            text = { Text("Add reminder") },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
        )
    }

    if (adding || editing != null) {
        ReminderDialog(
            existing = editing,
            newId = Store.newReminderId(),
            onDismiss = { adding = false; editing = null },
            onSave = {
                save(it)
                adding = false
                editing = null
            },
        )
    }
}

@Composable
private fun QuickSetup(onWater: () -> Unit, onMeals: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Quick start", style = MaterialTheme.typography.titleLarge)
            Text("Tap one to set up a few reminders. You can change or remove any of them later.")
            Button(onClick = onWater, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.WaterDrop, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Water every 2 hours, 8 AM – 8 PM")
            }
            FilledTonalButton(onClick = onMeals, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Restaurant, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Meals at 8 AM, 12:30 PM, 6:30 PM")
            }
        }
    }
}

@Composable
private fun NotificationsOffCard(onFix: () -> Unit) {
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.NotificationsOff, contentDescription = null)
            Spacer(Modifier.width(12.dp))
            Text("Notifications are off, so reminders can't alert you.", Modifier.weight(1f))
            Button(onClick = onFix) { Text("Turn on") }
        }
    }
}

@Composable
private fun ReminderRow(reminder: Reminder, onClick: () -> Unit, onToggle: (Boolean) -> Unit, onDelete: () -> Unit) {
    val context = LocalContext.current
    val alpha = if (reminder.enabled) 1f else 0.5f
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(start = 16.dp, end = 4.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                when (reminder.type) {
                    ReminderType.WATER -> Icons.Filled.WaterDrop
                    ReminderType.MEAL -> Icons.Filled.Restaurant
                    ReminderType.OTHER -> Icons.Filled.Alarm
                },
                contentDescription = reminder.type.title,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = alpha),
            )
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    formatTime(context, reminder.hour, reminder.minute),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = alpha),
                )
                Text(
                    reminder.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = alpha),
                )
            }
            Switch(checked = reminder.enabled, onCheckedChange = onToggle)
            IconButton(onClick = onDelete) { Icon(Icons.Filled.Delete, contentDescription = "Delete reminder") }
        }
    }
}

private fun formatTime(context: Context, hour: Int, minute: Int): String {
    val cal = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, hour)
        set(Calendar.MINUTE, minute)
    }
    return android.text.format.DateFormat.getTimeFormat(context).format(cal.time)
}

private fun openNotificationSettings(context: Context) {
    context.startActivity(
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
    )
}
