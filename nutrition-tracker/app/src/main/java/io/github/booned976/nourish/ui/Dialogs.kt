package io.github.booned976.nourish.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.booned976.nourish.data.FoodEntry
import io.github.booned976.nourish.data.Goals
import io.github.booned976.nourish.data.Reminder
import io.github.booned976.nourish.data.ReminderType
import io.github.booned976.nourish.data.fromDisplay
import io.github.booned976.nourish.data.toDisplay

private fun String.digits() = filter { it.isDigit() }.take(5)

@Composable
private fun NumberField(label: String, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = value,
        onValueChange = { onChange(it.digits()) },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
        modifier = modifier,
    )
}

@Composable
fun AddFoodDialog(recent: List<FoodEntry>, onDismiss: () -> Unit, onSave: (FoodEntry) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var calories by rememberSaveable { mutableStateOf("") }
    var protein by rememberSaveable { mutableStateOf("") }
    var carbs by rememberSaveable { mutableStateOf("") }
    var fat by rememberSaveable { mutableStateOf("") }
    val valid = name.isNotBlank() && calories.toIntOrNull() != null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add food") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (recent.isNotEmpty()) {
                    Text("Eaten before (tap to fill in)", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(recent, key = { it.id }) { food ->
                            SuggestionChip(
                                onClick = {
                                    name = food.name
                                    calories = food.calories.toString()
                                    protein = food.protein.takeIf { it > 0 }?.toString().orEmpty()
                                    carbs = food.carbs.takeIf { it > 0 }?.toString().orEmpty()
                                    fat = food.fat.takeIf { it > 0 }?.toString().orEmpty()
                                },
                                label = { Text(food.name) },
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(60) },
                    label = { Text("What did you eat?") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth(),
                )
                NumberField("Calories", calories, { calories = it }, Modifier.fillMaxWidth())
                Text("Optional, in grams", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberField("Protein", protein, { protein = it }, Modifier.weight(1f))
                    NumberField("Carbs", carbs, { carbs = it }, Modifier.weight(1f))
                    NumberField("Fat", fat, { fat = it }, Modifier.weight(1f))
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = valid,
                onClick = {
                    val now = System.currentTimeMillis()
                    onSave(
                        FoodEntry(
                            id = now,
                            name = name.trim(),
                            calories = calories.toIntOrNull() ?: 0,
                            protein = protein.toIntOrNull() ?: 0,
                            carbs = carbs.toIntOrNull() ?: 0,
                            fat = fat.toIntOrNull() ?: 0,
                            time = now,
                        ),
                    )
                },
            ) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun GoalsDialog(goals: Goals, onDismiss: () -> Unit, onSave: (Goals) -> Unit) {
    var ounces by rememberSaveable { mutableStateOf(goals.useOunces) }
    var water by rememberSaveable { mutableStateOf(goals.toDisplay(goals.waterMl).toString()) }
    var glass by rememberSaveable { mutableStateOf(goals.toDisplay(goals.glassMl).toString()) }
    var calories by rememberSaveable { mutableStateOf(goals.calories.toString()) }

    fun switchUnit(toOunces: Boolean) {
        if (toOunces == ounces) return
        val asMl = { s: String -> fromDisplay(s.toIntOrNull() ?: 0, ounces) }
        val shown = Goals(useOunces = toOunces)
        water = shown.toDisplay(asMl(water)).toString()
        glass = shown.toDisplay(asMl(glass)).toString()
        ounces = toOunces
    }

    val unit = if (ounces) "oz" else "ml"
    val valid = (water.toIntOrNull() ?: 0) > 0 && (glass.toIntOrNull() ?: 0) > 0 && (calories.toIntOrNull() ?: 0) > 0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Daily goals") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Units", modifier = Modifier.weight(1f))
                    FilterChip(selected = !ounces, onClick = { switchUnit(false) }, label = { Text("ml") })
                    FilterChip(selected = ounces, onClick = { switchUnit(true) }, label = { Text("oz") })
                }
                NumberField("Water goal per day ($unit)", water, { water = it }, Modifier.fillMaxWidth())
                NumberField("One glass ($unit)", glass, { glass = it }, Modifier.fillMaxWidth())
                NumberField("Calorie goal per day", calories, { calories = it }, Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton(
                enabled = valid,
                onClick = {
                    onSave(
                        Goals(
                            waterMl = fromDisplay(water.toInt(), ounces),
                            glassMl = fromDisplay(glass.toInt(), ounces),
                            calories = calories.toInt(),
                            useOunces = ounces,
                        ),
                    )
                },
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderDialog(existing: Reminder?, newId: Int, onDismiss: () -> Unit, onSave: (Reminder) -> Unit) {
    val context = LocalContext.current
    var type by rememberSaveable { mutableStateOf(existing?.type ?: ReminderType.WATER) }
    var label by rememberSaveable { mutableStateOf(existing?.label.orEmpty()) }
    val time = rememberTimePickerState(
        initialHour = existing?.hour ?: 9,
        initialMinute = existing?.minute ?: 0,
        is24Hour = android.text.format.DateFormat.is24HourFormat(context),
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "New reminder" else "Edit reminder") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReminderType.entries.forEach { t ->
                        FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.title) })
                    }
                }
                TimePicker(state = time)
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it.take(60) },
                    label = { Text("Message (optional)") },
                    placeholder = { Text(type.defaultLabel) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    "Goes off every day at this time.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(
                    Reminder(
                        id = existing?.id ?: newId,
                        hour = time.hour,
                        minute = time.minute,
                        type = type,
                        label = label.trim(),
                        enabled = true,
                    ),
                )
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
