package com.puzzlebench.ai.altitudtracker.ui.alert

import altitudtracker.shared.generated.resources.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import com.puzzlebench.ai.altitudtracker.data.SensorReading
import com.puzzlebench.ai.altitudtracker.ui.components.SectionCard
import com.puzzlebench.ai.altitudtracker.ui.components.signedMetres
import com.puzzlebench.ai.altitudtracker.ui.theme.Spacing
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun Tonight(reading: SensorReading) {
    SectionCard(stringResource(Res.string.tonight_title)) {
        DetailRow(Res.string.sleep_here, stringResource(Res.string.value_metres, reading.sleepAltitude))
        reading.originAltitude?.let { DetailRow(Res.string.sleep_gain, signedMetres(reading.sleepAltitude - it)) }
    }
}

@Composable
private fun DetailRow(label: StringResource, value: String) {
    Row(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        Text(
            stringResource(label),
            Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(value, style = MaterialTheme.typography.titleMedium)
    }
}
