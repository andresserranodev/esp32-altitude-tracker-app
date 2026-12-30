package com.puzzlebench.ai.altitudtracker.platform

/** Seconds that the time zone of the phone adds to UTC at that [time], in seconds since 1970. */
expect fun utcOffset(time: Long): Long
