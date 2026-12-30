package com.puzzlebench.ai.altitudtracker.ui

import altitudtracker.shared.generated.resources.*
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import org.jetbrains.compose.resources.stringResource

/** Tells that the debug mode changed. */
@Composable
fun DebugMessage(debugEnabled: Boolean, snackbar: SnackbarHostState) {
    var announced by remember { mutableStateOf(debugEnabled) }
    val message = stringResource(if (debugEnabled) Res.string.debug_on else Res.string.debug_off)
    LaunchedEffect(debugEnabled) {
        if (announced == debugEnabled) return@LaunchedEffect
        announced = debugEnabled
        snackbar.showSnackbar(message)
    }
}
