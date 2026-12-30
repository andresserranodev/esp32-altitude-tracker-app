package com.puzzlebench.ai.altitudtracker.platform

import platform.Foundation.NSCalendar

actual fun firstDayOfWeek(): Int = NSCalendar.currentCalendar.firstWeekday.toInt() - 1
