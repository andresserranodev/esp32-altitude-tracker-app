package com.puzzlebench.ai.altitudtracker.ui.history

import altitudtracker.shared.generated.resources.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.puzzlebench.ai.altitudtracker.data.AlertLevel
import com.puzzlebench.ai.altitudtracker.data.Night
import com.puzzlebench.ai.altitudtracker.data.SensorReading
import com.puzzlebench.ai.altitudtracker.ui.components.AppIcon
import com.puzzlebench.ai.altitudtracker.ui.components.ErrorCard
import com.puzzlebench.ai.altitudtracker.ui.components.GlassButton
import com.puzzlebench.ai.altitudtracker.ui.components.GlassSurface
import com.puzzlebench.ai.altitudtracker.ui.components.IconTile
import com.puzzlebench.ai.altitudtracker.ui.components.PrimaryButton
import com.puzzlebench.ai.altitudtracker.ui.theme.LARGE_TEXT
import com.puzzlebench.ai.altitudtracker.ui.theme.Spacing
import com.puzzlebench.ai.altitudtracker.ui.theme.levelColors
import com.puzzlebench.ai.altitudtracker.ui.viewmodel.MonitorState
import com.puzzlebench.ai.altitudtracker.ui.viewmodel.NightRequest
import org.jetbrains.compose.resources.stringResource

/**
 * Records where the user slept. It asks for it in the morning: the record starts a new day on the
 * board, so doing it before sleeping would lower the alert of that same night.
 */
@Composable
fun RecordNightCard(
    reading: SensorReading,
    state: MonitorState,
    connected: Boolean,
    now: Long,
    onRecord: () -> Unit,
    onUndo: (Night) -> Unit,
) {
    val lastNight = state.nights?.firstOrNull()?.takeIf { it.isRecent(now) }
    val sending = state.nightRequest == NightRequest.SENDING
    val canSend = connected && !sending && state.nights != null && reading.simulatedCase == null

    GlassSurface(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (LocalDensity.current.fontScale < LARGE_TEXT) {
                    val scheme = MaterialTheme.colorScheme
                    IconTile(Res.drawable.ic_bedtime, scheme.secondaryContainer, scheme.onSecondaryContainer, 48.dp)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.micro)) {
                    Text(
                        stringResource(Res.string.record_title),
                        Modifier.semantics { heading() },
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        stringResource(Res.string.record_text),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (lastNight != null) RecordedBanner(lastNight)
            if (state.nightRequest == NightRequest.FAILED) ErrorCard(stringResource(Res.string.record_failed))
            if (reading.simulatedCase != null) {
                Text(stringResource(Res.string.record_simulated), style = MaterialTheme.typography.bodyMedium)
            }
            if (lastNight == null) {
                val altitude = reading.altitude
                PrimaryButton(
                    when {
                        sending -> stringResource(Res.string.record_sending)
                        altitude == null || reading.simulatedCase != null -> stringResource(Res.string.record)
                        else -> stringResource(Res.string.record_at, altitude)
                    },
                    Res.drawable.ic_add_circle,
                    onRecord,
                    enabled = canSend && altitude != null,
                )
            } else {
                GlassButton(
                    stringResource(if (sending) Res.string.record_sending else Res.string.record_undo),
                    { onUndo(lastNight) },
                    Modifier.fillMaxWidth(),
                    icon = Res.drawable.ic_undo,
                    enabled = canSend,
                )
            }
        }
    }
}

@Composable
private fun RecordedBanner(night: Night) {
    val colors = levelColors(AlertLevel.OK)
    Surface(Modifier.fillMaxWidth(), MaterialTheme.shapes.medium, colors.container, colors.onContainer) {
        Row(
            Modifier.padding(Spacing.sm, Spacing.xs),
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppIcon(Res.drawable.ic_check_circle, size = 18.dp)
            Text(
                stringResource(Res.string.recorded_at, night.sleepAltitude),
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}
