package com.puzzlebench.ai.altitudtracker.ui.settings

import altitudtracker.shared.generated.resources.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import com.puzzlebench.ai.altitudtracker.ui.components.AlertScaffold
import com.puzzlebench.ai.altitudtracker.ui.components.AppIcon
import com.puzzlebench.ai.altitudtracker.ui.components.BackAndTitle
import com.puzzlebench.ai.altitudtracker.ui.components.BodyText
import com.puzzlebench.ai.altitudtracker.ui.components.ErrorCard
import com.puzzlebench.ai.altitudtracker.ui.components.GlassSurface
import com.puzzlebench.ai.altitudtracker.ui.components.VersionLabel
import com.puzzlebench.ai.altitudtracker.ui.components.behindSheet
import com.puzzlebench.ai.altitudtracker.ui.theme.isDarkTheme
import com.puzzlebench.ai.altitudtracker.ui.viewmodel.ConnectionStatus
import com.puzzlebench.ai.altitudtracker.ui.viewmodel.MonitorState
import org.jetbrains.compose.resources.stringResource

/** The board in use, the theme, the version and, in the debug mode, the simulation. */
@Composable
fun SettingsScreen(
    state: MonitorState,
    debugEnabled: Boolean,
    onBack: () -> Unit,
    onRename: (String) -> Unit,
    onDisconnect: () -> Unit,
    onSimulate: (case: Int) -> Unit,
    onToggleTheme: () -> Unit,
    onVersionTap: () -> Unit,
) {
    val connected = state.status == ConnectionStatus.CONNECTED
    var renaming by rememberSaveable { mutableStateOf(false) }
    var disconnecting by rememberSaveable { mutableStateOf(false) }
    AlertScaffold(
        Modifier.behindSheet(renaming),
        scroll = rememberScrollState(),
        onCloseNotice = null, // the whole notice is part of this screen
        header = { BackAndTitle(stringResource(Res.string.settings), onBack) },
    ) {
        if (state.renameFailed) ErrorCard(stringResource(Res.string.rename_failed))
        if (state.simulationFailed) ErrorCard(stringResource(Res.string.simulation_failed))
        GlassSurface(Modifier.fillMaxWidth()) {
            Column {
                state.board?.let {
                    Option(
                        stringResource(Res.string.settings_name),
                        if (connected) it.name else stringResource(Res.string.reconnecting_title),
                        Modifier.clickable(connected, role = Role.Button) { renaming = true },
                    ) { if (connected) AppIcon(Res.drawable.ic_edit) }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
                Option(
                    stringResource(Res.string.disconnect),
                    stringResource(Res.string.settings_disconnect_text),
                    Modifier.clickable(role = Role.Button) { disconnecting = true },
                ) { AppIcon(Res.drawable.ic_bluetooth_disabled) }
            }
        }
        SwitchCard(stringResource(Res.string.settings_dark_theme), isDarkTheme) { onToggleTheme() }
        BodyText(stringResource(Res.string.disclaimer))
        VersionLabel(onVersionTap)
        // Below the version, so that extra fast taps on it do not start the simulation.
        val case = state.reading?.simulatedCase
        if (debugEnabled || case != null) SimulationSwitch(case, state.simulationFailed, connected, onSimulate)
    }
    state.board?.let { NameSheet(renaming, it.name, connected, onRename) { renaming = false } }
    if (disconnecting) {
        DisconnectAlert(
            onDisconnect = {
                disconnecting = false
                onDisconnect()
            },
            onCancel = { disconnecting = false },
        )
    }
}
