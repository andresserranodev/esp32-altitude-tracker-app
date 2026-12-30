package com.puzzlebench.ai.altitudtracker.ui.alert

import altitudtracker.shared.generated.resources.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.puzzlebench.ai.altitudtracker.data.AlertLevel
import com.puzzlebench.ai.altitudtracker.data.SeaLevelAdvice
import com.puzzlebench.ai.altitudtracker.data.SensorReading
import com.puzzlebench.ai.altitudtracker.ui.components.AlertScaffold
import com.puzzlebench.ai.altitudtracker.ui.components.BackAndTitle
import com.puzzlebench.ai.altitudtracker.ui.components.BodyText
import com.puzzlebench.ai.altitudtracker.ui.components.SectionCard
import com.puzzlebench.ai.altitudtracker.ui.theme.levelColors
import org.jetbrains.compose.resources.stringResource

@Composable
fun AlertDetailsScreen(reading: SensorReading, connected: Boolean, onCloseNotice: (() -> Unit)?, onBack: () -> Unit) {
    AlertScaffold(
        scroll = rememberScrollState(),
        onCloseNotice = onCloseNotice,
        header = {
            BackAndTitle(stringResource(Res.string.alert_details), onBack)
        },
    ) {
        if (!connected) {
            SectionCard(
                stringResource(Res.string.reconnecting_title),
                icon = Res.drawable.ic_sync,
                colors = levelColors(AlertLevel.CAUTION),
            ) { Text(stringResource(Res.string.old_data), style = MaterialTheme.typography.bodyLarge) }
        }
        reading.simulatedCase?.let { SectionCard(stringResource(Res.string.simulated, it)) {} }
        AlertBanner(reading)
        SectionCard(stringResource(Res.string.full_message)) {
            BodyText(stringResource(levelTexts(reading.level).message))
        }
        // Before the travel advice, which is long, so that it needs no scrolling.
        SectionCard(
            stringResource(Res.string.emergency_title),
            icon = Res.drawable.ic_emergency,
            colors = levelColors(AlertLevel.CRITICAL),
        ) { Text(stringResource(Res.string.advice_urgent), style = MaterialTheme.typography.bodyLarge) }
        if (reading.advice != SeaLevelAdvice.NONE) TripAdvice(reading.advice)
        if (reading.altitude != null) Tonight(reading)
    }
}
