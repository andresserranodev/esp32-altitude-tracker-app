package com.puzzlebench.ai.altitudtracker.platform

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import java.text.SimpleDateFormat
import java.util.Date

@Composable
actual fun localDate(time: Long, pattern: String): String {
    val locale = LocalConfiguration.current.locales[0]
    // A weekday alone comes as "c", which the Java of the tests and previews does not know. "E" says the same.
    val best = DateFormat.getBestDateTimePattern(locale, pattern).replace('c', 'E')
    return SimpleDateFormat(best, locale).format(Date(time * 1000))
}
