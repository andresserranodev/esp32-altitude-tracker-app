package com.puzzlebench.ai.altitudtracker.ui.history

import altitudtracker.shared.generated.resources.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.puzzlebench.ai.altitudtracker.data.AlertLevel
import com.puzzlebench.ai.altitudtracker.data.SensorReading
import com.puzzlebench.ai.altitudtracker.platform.localDate
import com.puzzlebench.ai.altitudtracker.ui.components.GlassSurface
import com.puzzlebench.ai.altitudtracker.ui.theme.Spacing
import com.puzzlebench.ai.altitudtracker.ui.theme.levelColors
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private const val SHOWN_DAYS = 7
private const val NIGHT_LIMIT = 2500

/** Altitude at the top of the chart, unless a day was higher. */
private const val CHART_TOP = 3000
private val ChartHeight = 112.dp
private val SleepMark = 12.dp

/** Highest point and sleeping altitude of the last seven [days], which come with the newest first. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RouteProfile(days: List<Day>, reading: SensorReading, selected: Int, onSelect: (Int) -> Unit) {
    val limit = levelColors(AlertLevel.CAUTION)
    GlassSurface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge, raised = true) {
        Column(Modifier.padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.micro)) {
                    Text(
                        stringResource(Res.string.route_profile).uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    // The count of the board, because it is the one that changes the alerts.
                    if (reading.simulatedCase == null) {
                        Text(
                            pluralStringResource(
                                Res.plurals.nights_above,
                                reading.nightsAbove2500,
                                reading.nightsAbove2500,
                            ),
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                }
                Surface(shape = CircleShape, color = limit.container, contentColor = limit.onContainer) {
                    LegendItem(stringResource(Res.string.night_limit), Modifier.padding(Spacing.sm, Spacing.xs)) {
                        Box(Modifier.size(Spacing.md, 2.dp).background(limit.strong))
                    }
                }
            }
            Bars(days.take(SHOWN_DAYS), selected, limit.strong, onSelect)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                LegendItem(stringResource(Res.string.day_peak)) {
                    val color = MaterialTheme.colorScheme.primary.copy(alpha = 0.75f)
                    Box(Modifier.size(SleepMark).background(color, RoundedCornerShape(4.dp)))
                }
                LegendItem(stringResource(Res.string.sleep_altitude)) { Box(Modifier.sleepMark(limit.strong)) }
            }
        }
    }
}

@Composable
private fun LegendItem(text: String, modifier: Modifier = Modifier, mark: @Composable () -> Unit) {
    Row(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        mark()
        Text(text, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun Bars(days: List<Day>, selected: Int, limitColor: Color, onSelect: (Int) -> Unit) {
    val top = maxOf(CHART_TOP, days.maxOf { maxOf(it.peak, it.sleep ?: 0) })
    Row(
        Modifier.fillMaxWidth().drawBehind {
            val y = (Spacing.xs + ChartHeight * (1 - NIGHT_LIMIT.toFloat() / top)).toPx()
            drawLine(
                limitColor.copy(alpha = 0.7f),
                Offset(0f, y),
                Offset(size.width, y),
                1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx())),
            )
        },
        horizontalArrangement = Arrangement.spacedBy(Spacing.micro),
    ) {
        // The oldest day goes first, and each one keeps its place while the chart is not full.
        days.indices.reversed().forEach { index ->
            Bar(days[index], top, index == selected, limitColor, Modifier.weight(1f)) { onSelect(index) }
        }
        repeat(SHOWN_DAYS - days.size) { Spacer(Modifier.weight(1f)) }
    }
}

@Composable
private fun Bar(day: Day, top: Int, selected: Boolean, sleepColor: Color, modifier: Modifier, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.medium
    val peak = stringResource(Res.string.value_metres, day.peak)
    val sleep = day.sleep?.let { stringResource(Res.string.value_metres, it) }
    val description = listOfNotNull(
        dayName(day),
        "${stringResource(Res.string.day_peak)} $peak",
        sleep?.let { "${stringResource(Res.string.sleep_altitude)} $it" },
    ).joinToString()
    fun heightOf(altitude: Int) = ChartHeight * (altitude.coerceAtLeast(0).toFloat() / top)

    Column(
        modifier.clip(shape)
            .then(
                if (selected) {
                    Modifier.background(scheme.surfaceContainer.copy(alpha = 0.6f))
                        .border(2.dp, scheme.primary.copy(alpha = 0.4f), shape)
                } else {
                    Modifier
                },
            )
            .selectable(selected, onClick = onClick)
            .semantics { contentDescription = description }
            .padding(vertical = Spacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.micro),
    ) {
        Box(Modifier.height(ChartHeight), contentAlignment = Alignment.BottomCenter) {
            Box(
                Modifier.width(Spacing.md).height(heightOf(day.peak)).background(
                    scheme.primary.copy(alpha = if (selected) 1f else 0.45f),
                    RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp),
                ),
            )
            if (day.sleep != null) {
                Box(Modifier.offset(y = SleepMark / 2 - heightOf(day.sleep)).sleepMark(sleepColor))
            }
        }
        Text(
            day.time?.let { localDate(it, "d") } ?: "–",
            Modifier.clearAndSetSemantics {},
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) scheme.primary else scheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun Modifier.sleepMark(color: Color): Modifier =
    size(SleepMark).background(color, CircleShape).border(2.dp, MaterialTheme.colorScheme.surface, CircleShape)
