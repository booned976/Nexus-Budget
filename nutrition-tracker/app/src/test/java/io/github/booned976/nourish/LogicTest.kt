package io.github.booned976.nourish

import io.github.booned976.nourish.alarms.nextTrigger
import io.github.booned976.nourish.data.AppState
import io.github.booned976.nourish.data.FoodEntry
import io.github.booned976.nourish.data.Goals
import io.github.booned976.nourish.data.fromDisplay
import io.github.booned976.nourish.data.toDisplay
import io.github.booned976.nourish.data.totals
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class LogicTest {
    private val zone = ZoneId.of("America/New_York")

    @Test
    fun alarmLaterTodayRingsToday() {
        val now = ZonedDateTime.of(2026, 3, 10, 7, 30, 0, 0, zone)
        assertEquals(ZonedDateTime.of(2026, 3, 10, 8, 0, 0, 0, zone), nextTrigger(8, 0, now))
    }

    @Test
    fun alarmThatAlreadyPassedRingsTomorrow() {
        val now = ZonedDateTime.of(2026, 3, 10, 9, 0, 0, 0, zone)
        assertEquals(ZonedDateTime.of(2026, 3, 11, 8, 0, 0, 0, zone), nextTrigger(8, 0, now))
    }

    @Test
    fun alarmRingingNowIsSetForTomorrow() {
        val now = ZonedDateTime.of(2026, 3, 10, 8, 0, 0, 0, zone)
        assertEquals(ZonedDateTime.of(2026, 3, 11, 8, 0, 0, 0, zone), nextTrigger(8, 0, now))
    }

    @Test
    fun alarmKeepsLocalTimeAcrossDaylightSaving() {
        // Clocks go forward on 8 March 2026 in New York.
        val now = ZonedDateTime.of(2026, 3, 7, 21, 0, 0, 0, zone)
        assertEquals(ZonedDateTime.of(2026, 3, 8, 8, 0, 0, 0, zone), nextTrigger(8, 0, now))
    }

    @Test
    fun ouncesRoundTrip() {
        val oz = Goals(useOunces = true)
        assertEquals(8, oz.toDisplay(237))
        assertEquals(237, fromDisplay(8, ounces = true))
        assertEquals(250, Goals().toDisplay(250))
    }

    @Test
    fun totalsAddUp() {
        val list = listOf(
            FoodEntry(1, "Oats", 300, protein = 10, carbs = 50, fat = 5, time = 1),
            FoodEntry(2, "Eggs", 150, protein = 12, fat = 10, time = 2),
        )
        val t = list.totals()
        assertEquals(450, t.calories)
        assertEquals(22, t.protein)
        assertEquals(50, t.carbs)
        assertEquals(15, t.fat)
    }

    @Test
    fun recentFoodsAreNewestFirstWithoutRepeats() {
        val state = AppState(
            food = mapOf(
                "2026-03-09" to listOf(FoodEntry(1, "Apple", 95, time = 10), FoodEntry(2, "Toast", 120, time = 20)),
                "2026-03-10" to listOf(FoodEntry(3, "apple ", 100, time = 30)),
            ),
        )
        val recent = state.recentFoods()
        assertEquals(listOf(3L, 2L), recent.map { it.id })
    }
}
