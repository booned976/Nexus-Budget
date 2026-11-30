package io.github.booned976.nourish.data

import java.time.LocalDate
import kotlin.math.roundToInt

enum class ReminderType(val title: String, val defaultLabel: String) {
    WATER("Water", "Time to drink water"),
    MEAL("Meal", "Time to eat and log your food"),
    OTHER("Other", "Reminder"),
}

data class FoodEntry(
    val id: Long,
    val name: String,
    val calories: Int,
    val protein: Int = 0,
    val carbs: Int = 0,
    val fat: Int = 0,
    /** When it was logged, in epoch millis. */
    val time: Long,
)

data class Reminder(
    val id: Int,
    val hour: Int,
    val minute: Int,
    val type: ReminderType,
    val label: String,
    val enabled: Boolean = true,
) {
    val text: String get() = label.ifBlank { type.defaultLabel }
}

data class Goals(
    val waterMl: Int = 2000,
    val glassMl: Int = 250,
    val calories: Int = 2000,
    val useOunces: Boolean = false,
)

data class AppState(
    val goals: Goals = Goals(),
    /** Millilitres drunk per day, keyed by ISO date. */
    val water: Map<String, Int> = emptyMap(),
    /** Food eaten per day, keyed by ISO date. */
    val food: Map<String, List<FoodEntry>> = emptyMap(),
    val reminders: List<Reminder> = emptyList(),
) {
    fun waterOn(day: LocalDate): Int = water[day.toString()] ?: 0
    fun foodOn(day: LocalDate): List<FoodEntry> = food[day.toString()].orEmpty().sortedBy { it.time }

    /** Foods eaten before, newest first, one per name, so they can be logged again with one tap. */
    fun recentFoods(limit: Int = 10): List<FoodEntry> =
        food.values.flatten()
            .sortedByDescending { it.time }
            .distinctBy { it.name.trim().lowercase() }
            .take(limit)
}

data class Totals(val calories: Int, val protein: Int, val carbs: Int, val fat: Int)

fun List<FoodEntry>.totals() = Totals(
    calories = sumOf { it.calories },
    protein = sumOf { it.protein },
    carbs = sumOf { it.carbs },
    fat = sumOf { it.fat },
)

const val ML_PER_OZ = 29.5735

/** Shows a volume in the unit the user picked. */
fun Goals.volume(ml: Int): String =
    if (useOunces) "${toDisplay(ml)} oz" else "${"%,d".format(ml)} ml"

/** Millilitres to the number shown in the user's unit. */
fun Goals.toDisplay(ml: Int): Int = if (useOunces) (ml / ML_PER_OZ).roundToInt() else ml

/** A number typed in the user's unit back to millilitres. */
fun fromDisplay(value: Int, ounces: Boolean): Int = if (ounces) (value * ML_PER_OZ).roundToInt() else value
