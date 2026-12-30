package com.puzzlebench.ai.altitudtracker.ui

import altitudtracker.shared.generated.resources.*
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.puzzlebench.ai.altitudtracker.data.AlertLevel
import com.puzzlebench.ai.altitudtracker.data.SensorReading
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun DashboardScreen(
    reading: SensorReading,
    state: MonitorState,
    debugEnabled: Boolean,
    scroll: ScrollState,
    onDisconnect: () -> Unit,
    onOpenAlert: () -> Unit,
    onSimulate: (case: Int) -> Unit,
    onRename: (String) -> Unit,
    onVersionTap: () -> Unit,
    onToggleTheme: () -> Unit,
) {
    val connected = state.status == ConnectionStatus.CONNECTED
    AlertScaffold(
        scroll = scroll,
        header = {
            ConnectionBadge(connected, Modifier.weight(1f, fill = false).padding(end = Spacing.xs))
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                ThemeButton(onToggleTheme)
                GlassButton(stringResource(Res.string.disconnect), onDisconnect, icon = Res.drawable.ic_bluetooth_disabled)
            }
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
        if (reading.nightOverdue) ErrorCard(stringResource(Res.string.night_overdue))
        if (state.renameFailed) ErrorCard(stringResource(Res.string.rename_failed))
        state.board?.let { BoardName(it.name, connected, onRename) }
        // Above the button, so that extra fast taps on the version do not press it.
        VersionLabel(onVersionTap)
        if (debugEnabled && reading.simulatedCase == null) {
            GlassButton(stringResource(Res.string.simulate), { onSimulate(1) }, Modifier.fillMaxWidth(), enabled = connected)
        }
    }
}

@Composable
private fun ConnectionBadge(connected: Boolean, modifier: Modifier) {
    val colors = levelColors(if (connected) AlertLevel.OK else AlertLevel.CAUTION)
    GlassSurface(modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }, shape = CircleShape) {
        Row(
            Modifier.padding(horizontal = Spacing.sm, vertical = Spacing.xs),
            horizontalArrangement = Arrangement.spacedBy(Spacing.micro),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppIcon(
                if (connected) Res.drawable.ic_bluetooth_connected else Res.drawable.ic_sync,
                tint = if (isDarkTheme) colors.onContainer else colors.strong,
                size = 16.dp,
            )
            Text(
                stringResource(if (connected) Res.string.status_connected else Res.string.status_reconnecting),
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(minFontSize = 6.sp, maxFontSize = 12.sp),
            )
        }
    }
}

@Composable
private fun AltitudeHero(altitude: Int?) {
    GlassSurface(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        shape = MaterialTheme.shapes.extraLarge,
        raised = true,
    ) {
        Column(
            Modifier.padding(Spacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.micro),
        ) {
            Text(
                stringResource(Res.string.current_altitude).uppercase(),
                style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.6.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    altitude?.toString() ?: stringResource(Res.string.value_unknown),
                    Modifier.weight(1f, fill = false),
                    style = MaterialTheme.typography.displayLarge,
                    maxLines = 1,
                    // Large system text must not cut the number.
                    autoSize = TextAutoSize.StepBased(minFontSize = 24.sp, maxFontSize = 72.sp),
                )
                if (altitude != null) {
                    Text(
                        stringResource(Res.string.metres_unit),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun AlertCard(level: AlertLevel?, onClick: () -> Unit) {
    val colors = levelColors(level)
    val texts = levelTexts(level)
    GlassSurface(
        Modifier.fillMaxWidth(),
        color = colors.container.copy(alpha = 0.9f),
        contentColor = colors.onContainer,
        borderColor = colors.strong.copy(alpha = 0.5f),
        raised = true,
        onClick = onClick,
    ) {
        Row(
            Modifier.padding(Spacing.md),
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconTile(texts.icon, colors.strong, colors.onStrong, 48.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.micro)) {
                Text(levelLabel(level).uppercase(), style = MaterialTheme.typography.labelMedium)
                Text(stringResource(texts.message), style = MaterialTheme.typography.bodyLarge)
            }
            AppIcon(Res.drawable.ic_chevron_right)
        }
    }
}

@Composable
private fun Conditions(reading: SensorReading) {
    val unknown = stringResource(Res.string.value_unknown)
    CardPair {
        ConditionCard(
            Res.string.temperature,
            reading.temperatureCelsius?.let { stringResource(Res.string.value_celsius, it.oneDecimal()) } ?: unknown,
            Res.drawable.ic_thermostat,
            it,
        )
        ConditionCard(
            Res.string.pressure,
            reading.pressureHpa?.let { value -> stringResource(Res.string.value_hpa, value.oneDecimal()) } ?: unknown,
            Res.drawable.ic_compress,
            it,
        )
    }
}

@Composable
private fun ConditionCard(label: StringResource, value: String, icon: DrawableResource, modifier: Modifier) {
    GlassSurface(modifier.semantics(mergeDescendants = true) {}) {
        Column(Modifier.padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(label),
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                AppIcon(icon, tint = MaterialTheme.colorScheme.primary, size = 18.dp)
            }
            Text(value, style = MaterialTheme.typography.headlineMedium)
        }
    }
}

@Composable
private fun History(reading: SensorReading) {
    CardPair {
        HistoryCard(
            Res.string.slept_at,
            reading.originAltitude?.let { metres -> stringResource(Res.string.value_metres, metres) }
                ?: stringResource(Res.string.slept_unknown),
            it,
        )
        HistoryCard(
            Res.string.max_today,
            if (reading.altitude == null) stringResource(Res.string.value_unknown)
            else stringResource(Res.string.value_metres, reading.maxAltitude),
            it,
        )
    }
    CardPair {
        HistoryCard(
            Res.string.nights,
            pluralStringResource(Res.plurals.nights_count, reading.nightsAbove2500, reading.nightsAbove2500),
            it,
        )
        HistoryCard(Res.string.accumulated, signedMetres(reading.accumulatedAscent), it)
    }
}

@Composable
private fun HistoryCard(label: StringResource, value: String, modifier: Modifier) {
    GlassSurface(
        modifier.semantics(mergeDescendants = true) {},
        color = MaterialTheme.colorScheme.surface.copy(alpha = if (isDarkTheme) 0.55f else 0.65f),
    ) {
        Column(Modifier.padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(Spacing.micro)) {
            Text(
                stringResource(label),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(value, style = MaterialTheme.typography.titleMedium)
        }
    }
}

/** Two cards of the same size, side by side. [content] must give the modifier it receives to each one. */
@Composable
private fun CardPair(content: @Composable (Modifier) -> Unit) {
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
        content(Modifier.weight(1f).fillMaxHeight())
    }
}

@Composable
private fun ErrorCard(text: String) {
    val scheme = MaterialTheme.colorScheme
    GlassSurface(
        Modifier.fillMaxWidth(),
        color = scheme.errorContainer.copy(alpha = 0.9f),
        contentColor = scheme.onErrorContainer,
        borderColor = scheme.error.copy(alpha = 0.35f),
    ) { Text(text, Modifier.padding(Spacing.md), style = MaterialTheme.typography.bodyLarge) }
}

@Composable
private fun SimulationControls(case: Int, enabled: Boolean, onSimulate: (case: Int) -> Unit) {
    SectionCard(stringResource(Res.string.simulated, case)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            GlassButton(
                stringResource(Res.string.simulate_previous), { onSimulate(case - 1) }, Modifier.weight(1f),
                enabled = enabled && case > 1,
            )
            GlassButton(stringResource(Res.string.simulate_next), { onSimulate(case + 1) }, Modifier.weight(1f), enabled = enabled)
        }
        GlassButton(stringResource(Res.string.simulate_end), { onSimulate(0) }, Modifier.fillMaxWidth(), enabled = enabled)
    }
}
