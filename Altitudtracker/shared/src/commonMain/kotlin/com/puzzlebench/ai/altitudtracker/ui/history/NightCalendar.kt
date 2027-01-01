package com.puzzlebench.ai.altitudtracker.ui.history

import altitudtracker.shared.generated.resources.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.puzzlebench.ai.altitudtracker.platform.firstDayOfWeek
import com.puzzlebench.ai.altitudtracker.platform.localDate
import com.puzzlebench.ai.altitudtracker.ui.components.AppIcon
import com.puzzlebench.ai.altitudtracker.ui.theme.Spacing
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * One month at a time, where only the [choices] can be pressed. The one of Material needs a wider phone
 * than the smallest ones. [choices] has the newest date first and is never empty.
 */
@Composable
fun NightCalendar(choices: List<Long>, chosen: Long?, dates: NightDates, onChoose: (Long) -> Unit) {
    var month by rememberSaveable { mutableIntStateOf(monthOf(chosen ?: choices.first())) }
    val firstDay = firstDayOfWeek()
    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MonthButton(Res.drawable.ic_chevron_left, Res.string.month_previous, month > monthOf(choices.last())) {
                month--
            }
            Text(
                localDate(dates.noonOf(firstDateOf(month)), "yMMMM").replaceFirstChar(Char::uppercaseChar),
                Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
            MonthButton(Res.drawable.ic_chevron_right, Res.string.month_next, month < monthOf(choices.first())) {
                month++
            }
        }
        // Every date says its weekday to screen readers.
        Row(Modifier.clearAndSetSemantics {}) {
            repeat(7) { place ->
                // 1970-01-04 was a Sunday.
                Text(
                    localDate(dates.noonOf(3L + firstDay + place), "EEEE").take(1).uppercase(),
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
        Column(Modifier.selectableGroup()) {
            weeksOf(month, firstDay).forEach { week ->
                Row {
                    week.forEach { date ->
                        Box(Modifier.weight(1f).heightIn(min = 44.dp), contentAlignment = Alignment.Center) {
                            if (date != null) {
                                DateCell(
                                    number = date - firstDateOf(month) + 1,
                                    name = localDate(dates.noonOf(date), "EEEEdMMMM"),
                                    selected = date == chosen,
                                    enabled = date in choices,
                                ) { onChoose(date) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthButton(icon: DrawableResource, description: StringResource, enabled: Boolean, onClick: () -> Unit) {
    val text = stringResource(description)
    IconButton(onClick, Modifier.size(Spacing.touch).semantics { contentDescription = text }, enabled) { AppIcon(icon) }
}

@Composable
private fun DateCell(number: Long, name: String, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Box(
        Modifier.fillMaxWidth().heightIn(min = 44.dp).clip(CircleShape)
            .background(if (selected) scheme.primary else scheme.surface.copy(alpha = 0f))
            .selectable(selected, enabled, Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = name },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            "$number",
            Modifier.clearAndSetSemantics {},
            style = MaterialTheme.typography.bodyLarge,
            color = when {
                selected -> scheme.onPrimary
                enabled -> scheme.onSurface
                else -> scheme.onSurface.copy(alpha = 0.35f)
            },
            maxLines = 1,
            softWrap = false,
        )
    }
}
