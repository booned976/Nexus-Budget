package io.github.booned976.nourish.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/**
 * Everything the app knows lives in one small JSON document in SharedPreferences.
 * The amount of data is tiny (a few entries a day), so this keeps the app simple and fast.
 */
object Store {
    private const val KEY = "state"
    private const val KEEP_DAYS = 365L

    private var prefs: SharedPreferences? = null
    private val _state = MutableStateFlow(AppState())
    val state: StateFlow<AppState> = _state.asStateFlow()

    @Synchronized
    fun init(context: Context) {
        if (prefs != null) return
        val p = context.applicationContext.getSharedPreferences("nourish", Context.MODE_PRIVATE)
        prefs = p
        _state.value = p.getString(KEY, null)?.let { runCatching { decode(JSONObject(it)) }.getOrNull() } ?: AppState()
    }

    @Synchronized
    private fun update(transform: (AppState) -> AppState) {
        val next = prune(transform(_state.value))
        _state.value = next
        prefs?.edit()?.putString(KEY, encode(next).toString())?.apply()
    }

    fun addWater(day: LocalDate, deltaMl: Int) = update { s ->
        val key = day.toString()
        val amount = ((s.water[key] ?: 0) + deltaMl).coerceAtLeast(0)
        s.copy(water = s.water + (key to amount))
    }

    fun addFood(day: LocalDate, entry: FoodEntry) = update { s ->
        val key = day.toString()
        s.copy(food = s.food + (key to (s.food[key].orEmpty() + entry)))
    }

    fun deleteFood(day: LocalDate, id: Long) = update { s ->
        val key = day.toString()
        s.copy(food = s.food + (key to s.food[key].orEmpty().filterNot { it.id == id }))
    }

    fun setGoals(goals: Goals) = update { it.copy(goals = goals) }

    fun upsertReminder(reminder: Reminder) = update { s ->
        val others = s.reminders.filterNot { it.id == reminder.id }
        s.copy(reminders = (others + reminder).sortedWith(compareBy({ it.hour }, { it.minute })))
    }

    fun deleteReminder(id: Int) = update { s -> s.copy(reminders = s.reminders.filterNot { it.id == id }) }

    fun newReminderId(): Int = (_state.value.reminders.maxOfOrNull { it.id } ?: 0) + 1

    private fun prune(s: AppState): AppState {
        val cutoff = LocalDate.now().minusDays(KEEP_DAYS).toString()
        return s.copy(
            water = s.water.filterKeys { it >= cutoff },
            food = s.food.filter { (k, v) -> k >= cutoff && v.isNotEmpty() },
        )
    }

    private fun encode(s: AppState) = JSONObject().apply {
        put("goals", JSONObject().apply {
            put("waterMl", s.goals.waterMl)
            put("glassMl", s.goals.glassMl)
            put("calories", s.goals.calories)
            put("useOunces", s.goals.useOunces)
        })
        put("water", JSONObject().apply { s.water.forEach { (k, v) -> put(k, v) } })
        put("food", JSONObject().apply {
            s.food.forEach { (day, list) ->
                put(day, JSONArray().apply {
                    list.forEach { f ->
                        put(JSONObject().apply {
                            put("id", f.id); put("name", f.name); put("calories", f.calories)
                            put("protein", f.protein); put("carbs", f.carbs); put("fat", f.fat)
                            put("time", f.time)
                        })
                    }
                })
            }
        })
        put("reminders", JSONArray().apply {
            s.reminders.forEach { r ->
                put(JSONObject().apply {
                    put("id", r.id); put("hour", r.hour); put("minute", r.minute)
                    put("type", r.type.name); put("label", r.label); put("enabled", r.enabled)
                })
            }
        })
    }

    private fun decode(o: JSONObject): AppState {
        val g = o.optJSONObject("goals") ?: JSONObject()
        val defaults = Goals()
        val goals = Goals(
            waterMl = g.optInt("waterMl", defaults.waterMl),
            glassMl = g.optInt("glassMl", defaults.glassMl),
            calories = g.optInt("calories", defaults.calories),
            useOunces = g.optBoolean("useOunces", defaults.useOunces),
        )
        val water = buildMap<String, Int> {
            o.optJSONObject("water")?.let { w -> w.keys().forEach { put(it, w.optInt(it)) } }
        }
        val food = buildMap<String, List<FoodEntry>> {
            o.optJSONObject("food")?.let { f ->
                f.keys().forEach { day ->
                    val arr = f.optJSONArray(day) ?: return@forEach
                    put(day, (0 until arr.length()).map { i ->
                        val e = arr.getJSONObject(i)
                        FoodEntry(
                            id = e.optLong("id"),
                            name = e.optString("name"),
                            calories = e.optInt("calories"),
                            protein = e.optInt("protein"),
                            carbs = e.optInt("carbs"),
                            fat = e.optInt("fat"),
                            time = e.optLong("time"),
                        )
                    })
                }
            }
        }
        val reminders = o.optJSONArray("reminders")?.let { arr ->
            (0 until arr.length()).map { i ->
                val r = arr.getJSONObject(i)
                Reminder(
                    id = r.optInt("id"),
                    hour = r.optInt("hour"),
                    minute = r.optInt("minute"),
                    type = runCatching { ReminderType.valueOf(r.optString("type")) }.getOrDefault(ReminderType.OTHER),
                    label = r.optString("label"),
                    enabled = r.optBoolean("enabled", true),
                )
            }
        }.orEmpty()
        return AppState(goals, water, food, reminders)
    }
}
