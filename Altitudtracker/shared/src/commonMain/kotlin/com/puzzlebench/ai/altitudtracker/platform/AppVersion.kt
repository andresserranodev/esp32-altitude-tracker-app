package com.puzzlebench.ai.altitudtracker.platform

import androidx.compose.runtime.Composable

/** Version of the installed app, such as "1.0". */
@Composable
expect fun appVersion(): String
