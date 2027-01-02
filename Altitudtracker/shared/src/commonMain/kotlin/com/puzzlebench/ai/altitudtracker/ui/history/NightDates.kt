package com.puzzlebench.ai.altitudtracker.ui.history

import com.puzzlebench.ai.altitudtracker.data.Night

private const val DAY_SECONDS = 24L * 60 * 60

/** How far back the calendar goes. */
private const val SHOWN_DATES = 366

/** Any moment of the day when the night began: it is recorded in the morning, or before going to bed. */
val Night.beganAt: Long? get() = recordedAt?.let { it - Night.GAP_SECONDS }

/** Converts dates with the time zone of the phone. A date is the number of days since 1970. */
class NightDates(private val now: Long, private val utcOffset: (Long) -> Long) {
    fun dateOf(time: Long): Long = (time + utcOffset(time)).floorDiv(DAY_SECONDS)

    /** Noon, so that a change of hour does not move it to another date. */
    fun noonOf(date: Long): Long {
        val noon = date * DAY_SECONDS + DAY_SECONDS / 2
        return noon - utcOffset(noon)
    }

    /** What the board must save so that the night has that date. It is never in the future. */
    fun recordedAt(date: Long): Long = minOf(noonOf(date) + Night.GAP_SECONDS, now)

    /**
     * Dates that the night at [position] can have between the nights around it, or any past one with
     * [anyOrder]. The newest goes first.
     */
    fun choices(nights: List<Night>, position: Int, anyOrder: Boolean = false): List<Long> {
        val newer = nights.take(if (anyOrder) 0 else position).mapNotNull { it.recordedAt }.minOrNull()
        val older = nights.drop(if (anyOrder) nights.size else position + 1).mapNotNull { it.recordedAt }.maxOrNull()
        val last = dateOf((newer ?: now) - Night.GAP_SECONDS)
        val first = older?.let { dateOf(it - Night.GAP_SECONDS) } ?: Long.MIN_VALUE
        return generateSequence(last) { it - 1 }.take(SHOWN_DATES).takeWhile { it >= first }
            // On the same date as another night, the order depends on the hour.
            .filter { date ->
                recordedAt(date).let { (newer == null || it <= newer) && (older == null || it >= older) }
            }
            .toList()
    }
}
