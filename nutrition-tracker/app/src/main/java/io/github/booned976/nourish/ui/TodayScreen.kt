package io.github.booned976.nourish.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.booned976.nourish.data.AppState
import io.github.booned976.nourish.data.FoodEntry
import io.github.booned976.nourish.data.Store
import io.github.booned976.nourish.data.totals
import io.github.booned976.nourish.data.volume
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun TodayScreen(state: AppState) {
    var today by remember { mutableStateOf(LocalDate.now()) }
    var day by rememberSaveable { mutableStateOf(LocalDate.now()) }
    // When the app comes back after midnight, move on to the new day.
    LifecycleResumeEffect(Unit) {
        val now = LocalDate.now()
        if (now != today) {
            if (day == today) day = now
            today = now
        }
        onPauseOrDispose { }
    }

    var showAddFood by remember { mutableStateOf(false) }
    var showGoals by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            DayHeader(
                day = day,
                today = today,
                onPrev = { day = day.minusDays(1) },
                onNext = { if (day < today) day = day.plusDays(1) },
                onSettings = { showGoals = true },
            )
        }
        item { WaterCard(state, day) }
        item { FoodCard(state, day, onAdd = { showAddFood = true }) }

        val entries = state.foodOn(day)
        if (entries.isEmpty()) {
            item {
                Text(
                    "Nothing eaten logged yet. Tap \"Add food\" after each meal or snack.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
        } else {
            item { Text("Eaten", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 4.dp)) }
            items(entries, key = { it.id }) { entry -> FoodRow(entry, onDelete = { Store.deleteFood(day, entry.id) }) }
        }
    }

    if (showAddFood) {
        AddFoodDialog(
            recent = state.recentFoods(),
            onDismiss = { showAddFood = false },
            onSave = { food ->
                Store.addFood(day, food)
                showAddFood = false
            },
        )
    }
    if (showGoals) {
        GoalsDialog(goals = state.goals, onDismiss = { showGoals = false }, onSave = {
            Store.setGoals(it)
            showGoals = false
        })
    }
}

@Composable
private fun DayHeader(day: LocalDate, today: LocalDate, onPrev: () -> Unit, onNext: () -> Unit, onSettings: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onPrev) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous day")
        }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                when (day) {
                    today -> "Today"
                    today.minusDays(1) -> "Yesterday"
                    else -> day.format(DateTimeFormatter.ofPattern("EEEE"))
                },
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            Text(
                day.format(DateTimeFormatter.ofPattern("MMMM d")),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onNext, enabled = day < today) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next day")
        }
        IconButton(onClick = onSettings) {
            Icon(Icons.Filled.Settings, contentDescription = "Goals and settings")
        }
    }
}

@Composable
private fun WaterCard(state: AppState, day: LocalDate) {
    val goals = state.goals
    val drank = state.waterOn(day)
    val waterBlue = Color(0xFF2196F3)
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            CardTitle(Icons.Filled.WaterDrop, "Water", waterBlue)
            Text(
                "${goals.volume(drank)} of ${goals.volume(goals.waterMl)}",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Progress(drank.toFloat() / goals.waterMl.coerceAtLeast(1), waterBlue)
            if (drank >= goals.waterMl) {
                Text("Goal reached. Nice work!", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium)
            } else {
                Text(
                    "${goals.volume(goals.waterMl - drank)} to go",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(
                    onClick = { Store.addWater(day, goals.glassMl) },
                    modifier = Modifier.weight(1f).height(56.dp),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Glass", style = MaterialTheme.typography.titleMedium)
                }
                FilledTonalButton(
                    onClick = { Store.addWater(day, goals.glassMl * 2) },
                    modifier = Modifier.weight(1f).height(56.dp),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Bottle", style = MaterialTheme.typography.titleMedium)
                }
                OutlinedButton(
                    onClick = { Store.addWater(day, -goals.glassMl) },
                    enabled = drank > 0,
                    modifier = Modifier.height(56.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                ) {
                    Icon(Icons.Filled.Remove, contentDescription = "Remove a glass")
                }
            }
            Text(
                "Glass = ${goals.volume(goals.glassMl)} · Bottle = ${goals.volume(goals.glassMl * 2)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun FoodCard(state: AppState, day: LocalDate, onAdd: () -> Unit) {
    val goal = state.goals.calories
    val t = state.foodOn(day).totals()
    val foodGreen = Color(0xFF4CAF50)
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            CardTitle(Icons.Filled.Restaurant, "Food", foodGreen)
            Text(
                "${"%,d".format(t.calories)} of ${"%,d".format(goal)} cal",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Progress(t.calories.toFloat() / goal.coerceAtLeast(1), if (t.calories > goal) Color(0xFFFF9800) else foodGreen)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Macro("Protein", t.protein)
                Macro("Carbs", t.carbs)
                Macro("Fat", t.fat)
            }
            Button(onClick = onAdd, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Add food", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun CardTitle(icon: ImageVector, title: String, tint: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(28.dp))
        Spacer(Modifier.width(8.dp))
        Text(title, style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
private fun Progress(fraction: Float, color: Color) {
    LinearProgressIndicator(
        progress = { fraction.coerceIn(0f, 1f) },
        modifier = Modifier.fillMaxWidth().height(14.dp),
        color = color,
        trackColor = color.copy(alpha = 0.18f),
        strokeCap = StrokeCap.Round,
        gapSize = 0.dp,
        drawStopIndicator = {},
    )
}

@Composable
private fun Macro(name: String, grams: Int) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("$grams g", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text(name, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun FoodRow(entry: FoodEntry, onDelete: () -> Unit) {
    val context = LocalContext.current
    val time = android.text.format.DateFormat.getTimeFormat(context).format(java.util.Date(entry.time))
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(entry.name, style = MaterialTheme.typography.titleMedium)
                val macros = listOfNotNull(
                    "P ${entry.protein}g".takeIf { entry.protein > 0 },
                    "C ${entry.carbs}g".takeIf { entry.carbs > 0 },
                    "F ${entry.fat}g".takeIf { entry.fat > 0 },
                )
                Text(
                    (listOf(time, "${entry.calories} cal") + macros).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onDelete) { Icon(Icons.Filled.Delete, contentDescription = "Delete ${entry.name}") }
        }
    }
}
