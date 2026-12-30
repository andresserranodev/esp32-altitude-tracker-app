package com.puzzlebench.ai.altitudtracker.ui.history

import altitudtracker.shared.generated.resources.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.puzzlebench.ai.altitudtracker.data.Night
import com.puzzlebench.ai.altitudtracker.ui.components.AppIcon
import com.puzzlebench.ai.altitudtracker.ui.components.BodyText
import com.puzzlebench.ai.altitudtracker.ui.components.HalfSheet
import com.puzzlebench.ai.altitudtracker.ui.components.SheetButtons
import com.puzzlebench.ai.altitudtracker.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/**
 * Adds or corrects the date of a [night], or asks to delete it. [onSave] receives when it was recorded,
 * in seconds since 1970.
 */
@Composable
fun NightSheet(
    open: Boolean,
    night: Night,
    choices: List<Long>,
    dates: NightDates,
    canSave: Boolean,
    canDelete: Boolean,
    onSave: (Long) -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit,
) {
    HalfSheet(
        visible = open,
        icon = Res.drawable.ic_calendar,
        title = stringResource(if (night.recordedAt == null) Res.string.date_add else Res.string.night_edit),
        text = null, // it scrolls with the calendar, which needs the height
        onClose = onClose,
    ) {
        val current = night.beganAt?.let(dates::dateOf)
        var chosen by rememberSaveable { mutableStateOf(current) }
        Column(
            // The buttons always stay.
            Modifier.weight(1f, fill = false).heightIn(max = 560.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            BodyText(stringResource(Res.string.date_text, night.sleepAltitude))
            if (choices.isNotEmpty()) NightCalendar(choices, chosen, dates) { chosen = it }
        }
        SheetButtons(
            stringResource(Res.string.date_save),
            onClick = {
                onClose()
                chosen?.takeIf { it != current }?.let { onSave(dates.recordedAt(it)) }
            },
            enabled = canSave && chosen != null,
            onCancel = onClose,
        )
        TextButton(
            onDelete,
            Modifier.defaultMinSize(minHeight = Spacing.touch),
            enabled = canDelete,
            shape = MaterialTheme.shapes.medium,
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
        ) {
            AppIcon(Res.drawable.ic_delete, Modifier.padding(end = Spacing.xs), size = 18.dp)
            Text(stringResource(Res.string.night_delete), style = MaterialTheme.typography.labelLarge)
        }
    }
}
