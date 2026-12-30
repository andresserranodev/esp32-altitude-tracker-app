package com.puzzlebench.ai.altitudtracker.ui

import androidx.compose.runtime.Composable
import platform.Foundation.NSBundle

@Composable
actual fun appVersion(): String =
    NSBundle.mainBundle.objectForInfoDictionaryKey("CFBundleShortVersionString") as? String ?: ""
