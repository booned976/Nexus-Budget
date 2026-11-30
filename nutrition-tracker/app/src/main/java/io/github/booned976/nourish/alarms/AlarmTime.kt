package io.github.booned976.nourish.alarms

import java.time.ZonedDateTime

/** The next moment, strictly after [now], when a daily alarm at [hour]:[minute] should ring. */
fun nextTrigger(hour: Int, minute: Int, now: ZonedDateTime): ZonedDateTime {
    var candidate = now.toLocalDate().atTime(hour, minute).atZone(now.zone)
    if (!candidate.isAfter(now)) {
        candidate = now.toLocalDate().plusDays(1).atTime(hour, minute).atZone(now.zone)
    }
    return candidate
}
