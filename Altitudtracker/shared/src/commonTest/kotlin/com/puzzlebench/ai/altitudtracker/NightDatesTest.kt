package com.puzzlebench.ai.altitudtracker

import com.puzzlebench.ai.altitudtracker.data.AlertLevel
import com.puzzlebench.ai.altitudtracker.data.Night
import com.puzzlebench.ai.altitudtracker.ui.history.NightDates
import com.puzzlebench.ai.altitudtracker.ui.history.byDate
import com.puzzlebench.ai.altitudtracker.ui.history.firstDateOf
import com.puzzlebench.ai.altitudtracker.ui.history.monthOf
import com.puzzlebench.ai.altitudtracker.ui.history.weekdayOf
import com.puzzlebench.ai.altitudtracker.ui.history.weeksOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val HOUR = 3600L
private const val DAY = 24 * HOUR

/** 2025-12-30, in days since 1970. */
private const val TODAY = 20_452L

class NightDatesTest {
    /** The time zone of Colombia, at that hour of today. */
    private fun at(hour: Int, date: Long = TODAY) = date * DAY + (hour + 5) * HOUR

    private fun dates(now: Long) = NightDates(now) { -5 * HOUR }

    private fun night(recordedAt: Long?) = Night(recordedAt, 2560, 2612, 2541, AlertLevel.INFO, fromApp = false)

    @Test
    fun theDateSurvivesSavingIt() {
        for (hour in 0..23) {
            val dates = dates(at(hour))
            val choices = dates.choices(listOf(night(null)), 0)
            // In the morning, the last night began yesterday.
            assertEquals(if (hour < 12) TODAY - 1 else TODAY, choices.first())
            assertEquals(366, choices.size)
            choices.forEach {
                assertEquals(it, dates.dateOf(dates.recordedAt(it) - Night.GAP_SECONDS))
                assertTrue(dates.recordedAt(it) <= at(hour))
            }
        }
    }

    @Test
    fun knowsTheMonthsAndTheirWeeks() {
        val december = 2025 * 12 + 11
        assertEquals(december, monthOf(TODAY))
        assertEquals(TODAY - 29, firstDateOf(december))
        assertEquals(0, monthOf(0) - 1970 * 12)
        // Every date for 60 years belongs to the month that contains it, with leap years.
        for (date in 0L..21_915L) assertTrue(date in firstDateOf(monthOf(date))..<firstDateOf(monthOf(date) + 1))
        assertEquals(29, firstDateOf(2028 * 12 + 2) - firstDateOf(2028 * 12 + 1))

        assertEquals(2, weekdayOf(TODAY)) // Tuesday
        val weeks = weeksOf(december, firstDayOfWeek = 1)
        assertEquals(TODAY - 29, weeks.first().first()) // Monday, December 1
        assertEquals(listOf(TODAY - 1, TODAY, TODAY + 1, null, null, null, null), weeks.last())
        assertEquals(null, weeksOf(december, firstDayOfWeek = 0).first().first())
    }

    @Test
    fun ordersTheNightsByDateAndKeepsThePlaceOfTheOthers() {
        val nights = listOf(night(at(7, TODAY - 9)), night(null), night(at(7, TODAY)), night(at(7, TODAY - 3)))
        assertEquals(
            listOf(at(7, TODAY), null, at(7, TODAY - 3), at(7, TODAY - 9)),
            byDate(nights).map { it.recordedAt },
        )
    }

    @Test
    fun aNightStaysBetweenTheOthers() {
        val nights = listOf(night(at(7, TODAY)), night(null), night(null), night(at(7, TODAY - 4)))
        val dates = dates(at(8))
        // The newest began on TODAY - 1 and the oldest on TODAY - 5.
        assertEquals(listOf(TODAY - 1, TODAY - 2, TODAY - 3, TODAY - 4), dates.choices(nights, 1))
        assertEquals(listOf(TODAY - 1, TODAY - 2, TODAY - 3, TODAY - 4), dates.choices(nights, 2))
        assertEquals(TODAY - 5, dates.choices(nights, 3).first { it == TODAY - 5 })
        // The debug mode ignores the others.
        assertEquals(366, dates.choices(nights, 0, anyOrder = true).size)
        assertEquals(TODAY - 1, dates.choices(nights, 3, anyOrder = true).first())
        dates.choices(nights, 1).forEach {
            assertTrue(dates.recordedAt(it) in at(7, TODAY - 4)..at(7, TODAY))
        }
    }
}
