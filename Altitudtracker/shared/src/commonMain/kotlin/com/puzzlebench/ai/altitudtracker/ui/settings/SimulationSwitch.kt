package com.puzzlebench.ai.altitudtracker.ui.settings

import altitudtracker.shared.generated.resources.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

private val CONFIRMATION_TIME = 5.seconds

/** Moves at once, and goes back if the board does not confirm the change. */
@Composable
fun SimulationSwitch(case: Int?, failed: Boolean, enabled: Boolean, onSimulate: (case: Int) -> Unit) {
    val simulating = case != null
    var on by remember(simulating) { mutableStateOf(simulating) }
    LaunchedEffect(on, simulating, failed) {
        if (on == simulating) return@LaunchedEffect
        if (!failed) delay(CONFIRMATION_TIME)
        on = simulating
    }
    SwitchCard(
        stringResource(Res.string.simulate),
        on,
        if (case != null) stringResource(Res.string.simulated, case) else stringResource(Res.string.simulate_text),
        enabled,
    ) {
        on = it
        onSimulate(if (it) 1 else 0)
    }
}
