package com.puzzlebench.ai.altitudtracker.ui.history

// Months of the calendar. A date is the number of days since 1970, and a month is year * 12 + month, from 0.

private const val DAYS_IN_400_YEARS = 146_097L

/** Days from 0000-03-01 to 1970-01-01. With the year starting in March, February 29 is always its last day. */
private const val DAYS_TO_1970 = 719_468L

fun monthOf(date: Long): Int {
    val days = date + DAYS_TO_1970
    val era = days.floorDiv(DAYS_IN_400_YEARS)
    val dayOfEra = days.mod(DAYS_IN_400_YEARS)
    val yearOfEra = (dayOfEra - dayOfEra / 1460 + dayOfEra / 36_524 - dayOfEra / 146_096) / 365
    val dayOfYear = dayOfEra - (365 * yearOfEra + yearOfEra / 4 - yearOfEra / 100)
    val monthFromMarch = (5 * dayOfYear + 2) / 153
    return ((era * 400 + yearOfEra) * 12 + monthFromMarch + 2).toInt()
}

fun firstDateOf(month: Int): Long {
    val fromMarch = month - 2
    val year = fromMarch.floorDiv(12).toLong()
    val dayOfYear = (153 * fromMarch.mod(12) + 2) / 5
    return year * 365 + year.floorDiv(4L) - year.floorDiv(100L) + year.floorDiv(400L) + dayOfYear - DAYS_TO_1970
}

/** 0 is Sunday. */
fun weekdayOf(date: Long): Int = (date + 4).mod(7)

/** Weeks of a month, each one with seven dates. The places of other months are null. */
fun weeksOf(month: Int, firstDayOfWeek: Int): List<List<Long?>> {
    val first = firstDateOf(month)
    val before = (weekdayOf(first) - firstDayOfWeek).mod(7)
    val dates = List<Long?>(before) { null } + (first..<firstDateOf(month + 1))
    return dates.chunked(7) { week -> List(7) { week.getOrNull(it) } }
}
