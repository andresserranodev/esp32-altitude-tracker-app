package com.puzzlebench.ai.altitudtracker.platform

import java.util.TimeZone

actual fun utcOffset(time: Long): Long = TimeZone.getDefault().getOffset(time * 1000) / 1000L
