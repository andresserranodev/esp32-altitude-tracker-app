package com.puzzlebench.ai.altitudtracker.ui

import altitudtracker.shared.generated.resources.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.puzzlebench.ai.altitudtracker.data.AlertLevel
import com.puzzlebench.ai.altitudtracker.data.SeaLevelAdvice
import com.puzzlebench.ai.altitudtracker.data.SensorReading
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

class LevelTexts(
    val icon: DrawableResource,
    val name: StringResource,
    val headline: StringResource,
    val message: StringResource,
)

fun levelTexts(level: AlertLevel?): LevelTexts = when (level) {
    AlertLevel.OK ->
        LevelTexts(Res.drawable.ic_check_circle, Res.string.level_1_title, Res.string.level_1_headline, Res.string.level_1_message)
    AlertLevel.INFO ->
        LevelTexts(Res.drawable.ic_info, Res.string.level_2_title, Res.string.level_2_headline, Res.string.level_2_message)
    AlertLevel.CAUTION ->
        LevelTexts(Res.drawable.ic_warning, Res.string.level_3_title, Res.string.level_3_headline, Res.string.level_3_message)
    AlertLevel.HIGH_RISK ->
        LevelTexts(Res.drawable.ic_error, Res.string.level_4_title, Res.string.level_4_headline, Res.string.level_4_message)
    AlertLevel.CRITICAL ->
        LevelTexts(Res.drawable.ic_report, Res.string.level_5_title, Res.string.level_5_headline, Res.string.level_5_message)
    null -> LevelTexts(
        Res.drawable.ic_help, Res.string.level_unknown_title, Res.string.level_unknown_headline, Res.string.level_unknown_message,
    )
}

@Composable
fun levelLabel(level: AlertLevel?): String {
    val name = stringResource(levelTexts(level).name)
    return if (level == null) name else stringResource(Res.string.level_label, level.code, name)
}

@Composable
fun signedMetres(value: Int): String = (if (value > 0) "+" else "") + stringResource(Res.string.value_metres, value)

@Composable
fun AlertDetailsScreen(reading: SensorReading, connected: Boolean, onBack: () -> Unit, onToggleTheme: () -> Unit) {
    AlertScaffold(
        scroll = rememberScrollState(),
        header = {
            GlassIconButton(Res.drawable.ic_arrow_back, stringResource(Res.string.back), onBack)
            Text(
                stringResource(Res.string.alert_details),
                Modifier.weight(1f).padding(horizontal = Spacing.sm).semantics { heading() },
                style = MaterialTheme.typography.headlineMedium,
            )
            ThemeButton(onToggleTheme)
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

@Composable
private fun AlertBanner(reading: SensorReading) {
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

/** Only for a trip from sea level: the ESP32 decides when it applies. */
@Composable
private fun TripAdvice(advice: SeaLevelAdvice) {
    val high = advice == SeaLevelAdvice.MODERATE_HIGH
    SectionCard(stringResource(Res.string.advice_expect_title)) {
        BodyText(stringResource(if (high) Res.string.advice_expect_high else Res.string.advice_expect_moderate))
    }
    SectionCard(stringResource(Res.string.advice_title)) {
        Tip(
            Res.string.advice_stages_title,
            if (high) Res.string.advice_stages_high else Res.string.advice_stages_moderate,
        )
        Tip(Res.string.advice_first_title, Res.string.advice_first)
        Tip(Res.string.advice_food_title, Res.string.advice_food)
        Tip(Res.string.advice_clothes_title, Res.string.advice_clothes)
        Tip(Res.string.advice_doctor_title, Res.string.advice_doctor)
    }
}

@Composable
private fun Tip(title: StringResource, text: StringResource) {
    Column {
        Text(stringResource(title), style = MaterialTheme.typography.labelLarge)
        BodyText(stringResource(text))
    }
}

@Composable
private fun Tonight(reading: SensorReading) {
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
