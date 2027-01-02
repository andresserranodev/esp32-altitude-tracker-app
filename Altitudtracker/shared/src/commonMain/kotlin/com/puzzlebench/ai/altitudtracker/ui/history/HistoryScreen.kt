package com.puzzlebench.ai.altitudtracker.ui.history

import altitudtracker.shared.generated.resources.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.puzzlebench.ai.altitudtracker.data.AlertLevel
import com.puzzlebench.ai.altitudtracker.data.Night
import com.puzzlebench.ai.altitudtracker.data.SensorReading
import com.puzzlebench.ai.altitudtracker.platform.utcOffset
import com.puzzlebench.ai.altitudtracker.ui.components.AlertScaffold
import com.puzzlebench.ai.altitudtracker.ui.components.BackAndTitle
import com.puzzlebench.ai.altitudtracker.ui.components.BodyText
import com.puzzlebench.ai.altitudtracker.ui.components.ErrorCard
import com.puzzlebench.ai.altitudtracker.ui.components.SectionCard
import com.puzzlebench.ai.altitudtracker.ui.components.behindSheet
import com.puzzlebench.ai.altitudtracker.ui.theme.levelColors
import com.puzzlebench.ai.altitudtracker.ui.viewmodel.ConnectionStatus
import com.puzzlebench.ai.altitudtracker.ui.viewmodel.MonitorState
import com.puzzlebench.ai.altitudtracker.ui.viewmodel.NightRequest
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock

/**
 * The last days and their nights, and the button to record one. The board keeps the history. The debug mode
 * lets a night have any past date.
 */
@Composable
fun HistoryScreen(
    reading: SensorReading,
    state: MonitorState,
    debugEnabled: Boolean,
    onCloseNotice: (() -> Unit)?,
    onBack: () -> Unit,
    onRecordNight: () -> Unit,
    onDeleteNight: (Night) -> Unit,
    onChangeNightDate: (night: Night, recordedAt: Long) -> Unit,
    now: Long = Clock.System.now().epochSeconds,
) {
    val connected = state.status == ConnectionStatus.CONNECTED
    val nights = state.nights.orEmpty()
    val days = daysOf(reading, nights, now)
    // A new night moves every day one place, so the choice starts again.
    var selected by rememberSaveable(nights.size) { mutableIntStateOf(0) }

    // They keep the last level and night while their sheet closes.
    var explained by remember { mutableStateOf<Day?>(null) }
    var explaining by remember { mutableStateOf(false) }
    var edited by remember { mutableStateOf<Night?>(null) }
    var editing by remember { mutableStateOf(false) }
    var toDelete by remember { mutableStateOf<Night?>(null) }
    val canChangeDate = connected && state.nightRequest != NightRequest.SENDING
    // It changes the alerts, so the board rejects it during a simulation.
    val canDelete = canChangeDate && reading.simulatedCase == null

    AlertScaffold(
        Modifier.behindSheet(explaining || editing),
        scroll = rememberScrollState(),
        onCloseNotice = onCloseNotice,
        header = { BackAndTitle(stringResource(Res.string.history_title), onBack) },
    ) {
        if (!connected) {
            SectionCard(
                stringResource(Res.string.reconnecting_title),
                icon = Res.drawable.ic_sync,
                colors = levelColors(AlertLevel.CAUTION),
            ) { BodyText(stringResource(Res.string.old_data), levelColors(AlertLevel.CAUTION).onContainer) }
        }
        if (nights.isNotEmpty()) RouteProfile(days, reading, selected) { selected = it }
        RecordNightCard(reading, state, connected, now, onRecordNight) { toDelete = it }
        if (state.nightRequest == NightRequest.EDIT_FAILED) ErrorCard(stringResource(Res.string.edit_failed))
        DailyLog(
            days,
            state.nights,
            selected,
            onSelect = { selected = it },
            onExplain = {
                explained = it
                explaining = true
            },
            onEdit = {
                edited = it
                editing = true
            },
        )
    }
    explained?.let { LevelSheet(explaining, it.level) { explaining = false } }
    edited?.let { night ->
        val dates = NightDates(now, ::utcOffset)
        val position = nights.indexOf(night)
        val choices = remember(nights, position, dates.dateOf(now), debugEnabled) {
            if (position >= 0) dates.choices(nights, position, debugEnabled) else emptyList()
        }
        NightSheet(
            // A night recorded or deleted meanwhile can take it away.
            editing && position >= 0,
            night, choices, dates, canChangeDate, canDelete,
            onSave = { onChangeNightDate(night, it) },
            onDelete = {
                editing = false
                toDelete = night
            },
            onClose = { editing = false },
        )
    }
    toDelete?.let { night ->
        DeleteNightAlert(
            night,
            canDelete,
            onDelete = {
                toDelete = null
                onDeleteNight(night)
            },
            onCancel = { toDelete = null },
        )
    }
}
