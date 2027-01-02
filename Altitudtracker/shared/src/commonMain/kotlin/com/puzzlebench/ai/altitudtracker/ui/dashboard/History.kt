package com.puzzlebench.ai.altitudtracker.ui.dashboard

import altitudtracker.shared.generated.resources.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.semantics
import com.puzzlebench.ai.altitudtracker.data.SensorReading
import com.puzzlebench.ai.altitudtracker.ui.components.GlassSurface
import com.puzzlebench.ai.altitudtracker.ui.components.signedMetres
import com.puzzlebench.ai.altitudtracker.ui.theme.Spacing
import com.puzzlebench.ai.altitudtracker.ui.theme.isDarkTheme
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun History(reading: SensorReading) {
    CardPair {
        HistoryCard(
            Res.string.slept_at,
            reading.originAltitude?.let { metres -> stringResource(Res.string.value_metres, metres) }
                ?: stringResource(Res.string.slept_unknown),
            it,
        )
        HistoryCard(
            Res.string.max_today,
            if (reading.altitude == null) {
                stringResource(Res.string.value_unknown)
            } else {
                stringResource(Res.string.value_metres, reading.maxAltitude)
            },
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
