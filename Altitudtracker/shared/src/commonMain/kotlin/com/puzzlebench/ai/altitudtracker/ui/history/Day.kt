package com.puzzlebench.ai.altitudtracker.ui.history

import altitudtracker.shared.generated.resources.*
import androidx.compose.runtime.Composable
import com.puzzlebench.ai.altitudtracker.data.AlertLevel
import com.puzzlebench.ai.altitudtracker.data.Night
import com.puzzlebench.ai.altitudtracker.data.SensorReading
import com.puzzlebench.ai.altitudtracker.platform.localDate
import org.jetbrains.compose.resources.stringResource

/** From one recorded night to the next one. Altitudes are in metres. */
data class Day(
    /** Any moment of the day, in seconds since 1970. Null if the board did not know the time. */
    val time: Long?,
    val isToday: Boolean,
    val peak: Int,
    /** Null today, because the night has not been recorded. */
    val sleep: Int?,
    /** From where the user slept to the highest point. Null if no night was recorded before. */
    val ascent: Int?,
    val level: AlertLevel?,
    val fromApp: Boolean,
    /** Null today. */
    val night: Night? = null,
)

/**
 * Nights with the newest date first. The board keeps the order in which they were recorded, and the debug
 * mode can give them any date. One without date keeps its place.
 */
fun byDate(nights: List<Night>): List<Night> {
    val dated = nights.filter { it.recordedAt != null }.sortedByDescending { it.recordedAt }.iterator()
    return nights.map { if (it.recordedAt == null) it else dated.next() }
}

/** The newest first. A simulated reading or one without altitude says nothing about today. */
fun daysOf(reading: SensorReading, nights: List<Night>, now: Long): List<Day> {
    val today = if (reading.altitude == null || reading.simulatedCase != null) {
        null
    } else {
        Day(
            time = now,
            isToday = true,
            peak = reading.maxAltitude,
            sleep = null,
            ascent = reading.originAltitude?.let { reading.maxAltitude - it },
            level = reading.level,
            fromApp = false,
        )
    }
    return listOfNotNull(today) + byDate(nights).map { night ->
        Day(
            time = night.beganAt,
            isToday = false,
            peak = night.maxAltitude,
            sleep = night.sleepAltitude,
            ascent = night.originAltitude?.let { night.maxAltitude - it },
            level = night.level,
            fromApp = night.fromApp,
            night = night,
        )
    }
}

@Composable
fun dayName(day: Day): String = if (day.isToday && day.time != null) {
    stringResource(Res.string.today, localDate(day.time, "dMMM"))
} else {
    dateName(day.time)
}

@Composable
fun nightName(night: Night): String = dateName(night.beganAt)

@Composable
private fun dateName(time: Long?): String = if (time == null) {
    stringResource(Res.string.date_unknown)
} else {
    // Spanish writes the days in lower case, but here the name is a title.
    localDate(time, "EEEdMMM").replaceFirstChar(Char::uppercaseChar)
}
