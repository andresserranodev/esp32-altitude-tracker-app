package com.puzzlebench.ai.altitudtracker.ui.dashboard

import altitudtracker.shared.generated.resources.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.puzzlebench.ai.altitudtracker.ui.components.GlassButton
import com.puzzlebench.ai.altitudtracker.ui.components.SectionCard
import com.puzzlebench.ai.altitudtracker.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

@Composable
fun SimulationControls(case: Int, enabled: Boolean, onSimulate: (case: Int) -> Unit) {
    SectionCard(stringResource(Res.string.simulated, case)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            GlassButton(
                stringResource(Res.string.simulate_previous),
                { onSimulate(case - 1) },
                Modifier.weight(1f),
                enabled = enabled && case > 1,
            )
            GlassButton(
                stringResource(Res.string.simulate_next),
                { onSimulate(case + 1) },
                Modifier.weight(1f),
                enabled = enabled,
            )
        }
        GlassButton(
            stringResource(Res.string.simulate_end),
            { onSimulate(0) },
            Modifier.fillMaxWidth(),
            enabled = enabled,
        )
    }
}
