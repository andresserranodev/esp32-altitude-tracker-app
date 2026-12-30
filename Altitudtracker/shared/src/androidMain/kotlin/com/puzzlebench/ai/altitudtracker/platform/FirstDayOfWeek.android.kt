package com.puzzlebench.ai.altitudtracker.platform

import java.util.Calendar

actual fun firstDayOfWeek(): Int = Calendar.getInstance().firstDayOfWeek - Calendar.SUNDAY
