package com.puzzlebench.ai.altitudtracker.ui.dashboard

import altitudtracker.shared.generated.resources.*
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.puzzlebench.ai.altitudtracker.data.AlertLevel
import com.puzzlebench.ai.altitudtracker.data.SensorReading
import com.puzzlebench.ai.altitudtracker.ui.components.AlertScaffold
import com.puzzlebench.ai.altitudtracker.ui.components.BodyText
import com.puzzlebench.ai.altitudtracker.ui.components.ErrorCard
import com.puzzlebench.ai.altitudtracker.ui.components.GlassIconButton
import com.puzzlebench.ai.altitudtracker.ui.components.SectionCard
import com.puzzlebench.ai.altitudtracker.ui.theme.Spacing
import com.puzzlebench.ai.altitudtracker.ui.theme.levelColors
import com.puzzlebench.ai.altitudtracker.ui.viewmodel.ConnectionStatus
import com.puzzlebench.ai.altitudtracker.ui.viewmodel.MonitorState
import org.jetbrains.compose.resources.stringResource

@Composable
fun DashboardScreen(
    reading: SensorReading,
    state: MonitorState,
    scroll: ScrollState,
    onCloseNotice: (() -> Unit)?,
    onOpenAlert: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    onSimulate: (case: Int) -> Unit,
) {
    val connected = state.status == ConnectionStatus.CONNECTED
    AlertScaffold(
        scroll = scroll,
        onCloseNotice = onCloseNotice,
        header = {
            ConnectionInfo(state.board?.name, connected, Modifier.weight(1f).padding(end = Spacing.sm))
            GlassIconButton(Res.drawable.ic_settings, stringResource(Res.string.settings), onOpenSettings)
        },
    ) {
        if (!connected) {
            SectionCard(
                stringResource(Res.string.reconnecting_title),
                icon = Res.drawable.ic_sync,
                colors = levelColors(AlertLevel.CAUTION),
            ) { Text(stringResource(Res.string.old_data), style = MaterialTheme.typography.bodyLarge) }
        }
        reading.simulatedCase?.let { SimulationControls(it, connected, onSimulate) }
        if (state.simulationFailed) ErrorCard(stringResource(Res.string.simulation_failed))
        AltitudeHero(reading.altitude)
        AlertCard(reading.level, onOpenAlert)
        if (reading.suggestRestNight) {
            SectionCard(stringResource(Res.string.rest_night_title)) { BodyText(stringResource(Res.string.rest_night)) }
        }
        Conditions(reading)
        History(reading)
        HistoryLink(onOpenHistory)
        if (reading.nightOverdue) ErrorCard(stringResource(Res.string.night_overdue))
    }
}
