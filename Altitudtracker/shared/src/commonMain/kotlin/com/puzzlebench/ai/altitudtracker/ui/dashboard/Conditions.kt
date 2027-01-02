package com.puzzlebench.ai.altitudtracker.ui.dashboard

import altitudtracker.shared.generated.resources.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.puzzlebench.ai.altitudtracker.data.SensorReading
import com.puzzlebench.ai.altitudtracker.ui.components.AppIcon
import com.puzzlebench.ai.altitudtracker.ui.components.GlassSurface
import com.puzzlebench.ai.altitudtracker.ui.components.oneDecimal
import com.puzzlebench.ai.altitudtracker.ui.theme.Spacing
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun Conditions(reading: SensorReading) {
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
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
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
