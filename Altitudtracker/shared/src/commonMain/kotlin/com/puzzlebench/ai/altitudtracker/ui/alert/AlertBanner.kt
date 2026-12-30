package com.puzzlebench.ai.altitudtracker.ui.alert

import altitudtracker.shared.generated.resources.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.puzzlebench.ai.altitudtracker.data.SensorReading
import com.puzzlebench.ai.altitudtracker.ui.components.GlassSurface
import com.puzzlebench.ai.altitudtracker.ui.components.IconTile
import com.puzzlebench.ai.altitudtracker.ui.theme.Spacing
import com.puzzlebench.ai.altitudtracker.ui.theme.levelColors
import org.jetbrains.compose.resources.stringResource

@Composable
fun AlertBanner(reading: SensorReading) {
    val colors = levelColors(reading.level)
    val texts = levelTexts(reading.level)
    val altitude = reading.altitude?.let { " • " + stringResource(Res.string.value_metres, it) }.orEmpty()
    GlassSurface(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        color = colors.container.copy(alpha = 0.9f),
        contentColor = colors.onContainer,
        borderColor = colors.strong.copy(alpha = 0.5f),
        raised = true,
    ) {
        Row(
            Modifier.padding(Spacing.md),
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconTile(texts.icon, colors.strong, colors.onStrong, 56.dp)
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.micro)) {
                Text(levelLabel(reading.level).uppercase() + altitude, style = MaterialTheme.typography.labelMedium)
                Text(stringResource(texts.headline), style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}
