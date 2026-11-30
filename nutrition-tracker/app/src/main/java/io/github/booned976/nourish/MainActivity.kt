package io.github.booned976.nourish

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.booned976.nourish.alarms.AlarmScheduler
import io.github.booned976.nourish.alarms.Notifications
import io.github.booned976.nourish.data.Store
import io.github.booned976.nourish.ui.NourishTheme
import io.github.booned976.nourish.ui.RemindersScreen
import io.github.booned976.nourish.ui.TodayScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Store.init(this)
        Notifications.ensureChannel(this)
        // Alarms are lost if the app is force-stopped, so make sure they're set whenever it opens.
        AlarmScheduler.rescheduleAll(this)
        setContent { NourishTheme { NourishApp() } }
    }
}

@Composable
private fun NourishApp() {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val state by Store.state.collectAsStateWithLifecycle()
    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    icon = { Icon(Icons.Filled.Today, contentDescription = null) },
                    label = { Text("Today") },
                )
                NavigationBarItem(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    icon = { Icon(Icons.Filled.Alarm, contentDescription = null) },
                    label = { Text("Reminders") },
                )
            }
        },
    ) { padding ->
        Box(Modifier.padding(padding)) {
            when (tab) {
                0 -> TodayScreen(state)
                else -> RemindersScreen(state)
            }
        }
    }
}
