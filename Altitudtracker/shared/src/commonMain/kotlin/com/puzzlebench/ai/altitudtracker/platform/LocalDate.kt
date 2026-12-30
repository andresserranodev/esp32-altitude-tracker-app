package com.puzzlebench.ai.altitudtracker.platform

import androidx.compose.runtime.Composable

/**
 * Date in the language and time zone of the phone. [pattern] says which parts it has, such as
 * "EEEdMMM", and the phone chooses their order. [time] is in seconds since 1970.
 */
@Composable
expect fun localDate(time: Long, pattern: String): String
