package com.puzzlebench.ai.altitudtracker.platform

import androidx.compose.runtime.Composable
import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSLocale
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.Foundation.localeWithLocaleIdentifier
import platform.Foundation.preferredLanguages

@Composable
actual fun localDate(time: Long, pattern: String): String {
    val formatter = NSDateFormatter()
    // The language of the texts, which can differ from the region of the phone.
    (NSLocale.preferredLanguages.firstOrNull() as? String)?.let {
        formatter.locale = NSLocale.localeWithLocaleIdentifier(it)
    }
    formatter.setLocalizedDateFormatFromTemplate(pattern)
    return formatter.stringFromDate(NSDate.dateWithTimeIntervalSince1970(time.toDouble()))
}
