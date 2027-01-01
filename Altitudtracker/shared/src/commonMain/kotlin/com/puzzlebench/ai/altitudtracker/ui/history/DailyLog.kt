package com.puzzlebench.ai.altitudtracker.ui.history

import altitudtracker.shared.generated.resources.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.puzzlebench.ai.altitudtracker.data.AlertLevel
import com.puzzlebench.ai.altitudtracker.data.Night
import com.puzzlebench.ai.altitudtracker.ui.alert.levelTexts
import com.puzzlebench.ai.altitudtracker.ui.components.AppIcon
import com.puzzlebench.ai.altitudtracker.ui.components.BodyText
import com.puzzlebench.ai.altitudtracker.ui.components.GlassSurface
import com.puzzlebench.ai.altitudtracker.ui.components.PrimaryButton
import com.puzzlebench.ai.altitudtracker.ui.components.signedMetres
import com.puzzlebench.ai.altitudtracker.ui.theme.LARGE_TEXT
import com.puzzlebench.ai.altitudtracker.ui.theme.Spacing
import com.puzzlebench.ai.altitudtracker.ui.theme.levelColors
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * One card per recorded night. Its level opens an explanation, and the night can be edited. Today is only in
 * the chart, because its night is not recorded. [nights] is null while the history has not arrived from the board.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DailyLog(
    days: List<Day>,
    nights: List<Night>?,
    selected: Int,
    onSelect: (Int) -> Unit,
    onExplain: (Day) -> Unit,
    onEdit: (Night) -> Unit,
) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        FlowRow(
            Modifier.fillMaxWidth().padding(horizontal = Spacing.micro),
            horizontalArrangement = Arrangement.SpaceBetween,
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(Res.string.daily_log),
                Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleMedium,
            )
            if (!nights.isNullOrEmpty()) {
                Text(
                    pluralStringResource(Res.plurals.nights_recorded, nights.size, nights.size),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        days.forEachIndexed { index, day ->
            if (!day.isToday) DayCard(day, index == selected, { onSelect(index) }, { onExplain(day) }, onEdit)
        }
        if (nights == null) {
            BodyText(stringResource(Res.string.history_loading))
        } else if (nights.isEmpty()) {
            BodyText(stringResource(Res.string.history_empty))
        }
    }
}

@Composable
private fun DayCard(
    day: Day,
    isSelected: Boolean,
    onClick: () -> Unit,
    onExplain: () -> Unit,
    onEdit: (Night) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val content: @Composable () -> Unit = {
        Column(Modifier.padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(dayName(day), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                LevelBadge(day.level, onExplain)
            }
            DayValues(day)
            HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.35f))
            Row(verticalAlignment = Alignment.CenterVertically) {
                RecordedFrom(day, Modifier.weight(1f))
                day.night?.let { EditButton(dayName(day)) { onEdit(it) } }
            }
            if (day.night != null && day.night.recordedAt == null) MissingDate { onEdit(day.night) }
        }
    }
    val modifier = Modifier.fillMaxWidth().semantics { selected = isSelected }
    if (isSelected) {
        GlassSurface(
            modifier,
            borderColor = scheme.primary.copy(alpha = 0.6f),
            raised = true,
            onClick = onClick,
            content = content,
        )
    } else {
        GlassSurface(modifier, onClick = onClick, content = content)
    }
}

@Composable
private fun LevelBadge(level: AlertLevel?, onClick: () -> Unit) {
    val colors = levelColors(level)
    val texts = levelTexts(level)
    Surface(onClick, shape = CircleShape, color = colors.container, contentColor = colors.onContainer) {
        Row(
            Modifier.padding(Spacing.xs, Spacing.micro),
            horizontalArrangement = Arrangement.spacedBy(Spacing.micro),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppIcon(texts.icon, size = 14.dp)
            Text(stringResource(texts.name), style = MaterialTheme.typography.labelMedium)
            AppIcon(Res.drawable.ic_chevron_right, size = 14.dp)
        }
    }
}

@Composable
private fun EditButton(day: String, onClick: () -> Unit) {
    val description = stringResource(Res.string.night_edit_of, day)
    IconButton(onClick, Modifier.semantics { contentDescription = description }) {
        AppIcon(Res.drawable.ic_edit, tint = MaterialTheme.colorScheme.primary, size = 20.dp)
    }
}

/** The board did not know what day it was, so the user must say it. */
@Composable
private fun MissingDate(onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        Modifier.fillMaxWidth(),
        MaterialTheme.shapes.medium,
        scheme.secondaryContainer,
        scheme.onSecondaryContainer,
    ) {
        Column(Modifier.padding(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Text(stringResource(Res.string.date_missing), style = MaterialTheme.typography.bodyMedium)
            PrimaryButton(stringResource(Res.string.date_add), Res.drawable.ic_calendar, onClick)
        }
    }
}

@Composable
private fun DayValues(day: Day) {
    val unknown = stringResource(Res.string.value_unknown)
    val values = listOf(
        Res.string.log_peak to stringResource(Res.string.value_metres, day.peak),
        Res.string.log_sleep to (day.sleep?.let { stringResource(Res.string.value_metres, it) } ?: unknown),
        Res.string.log_ascent to (day.ascent?.let { signedMetres(it) } ?: unknown),
    )
    if (LocalDensity.current.fontScale < LARGE_TEXT) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            values.forEach { (label, value) ->
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.micro)) {
                    ValueLabel(label)
                    Text(value, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    } else {
        Column {
            values.forEach { (label, value) ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ValueLabel(label, Modifier.weight(1f))
                    Text(value, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}

@Composable
private fun ValueLabel(label: StringResource, modifier: Modifier = Modifier) {
    Text(
        stringResource(label),
        modifier,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun RecordedFrom(day: Day, modifier: Modifier) {
    val (icon, text) =
        if (day.fromApp) {
            Res.drawable.ic_smartphone to Res.string.recorded_from_app
        } else {
            Res.drawable.ic_bluetooth_connected to Res.string.recorded_from_board
        }
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(icon, tint = color, size = 14.dp)
        Text(stringResource(text), style = MaterialTheme.typography.labelMedium, color = color)
    }
}
