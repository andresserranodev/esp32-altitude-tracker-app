package com.puzzlebench.ai.altitudtracker.ui

import altitudtracker.shared.generated.resources.*
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.puzzlebench.ai.altitudtracker.data.AlertLevel
import com.puzzlebench.ai.altitudtracker.data.Board
import com.puzzlebench.ai.altitudtracker.data.LinkError
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun ConnectScreen(
    state: MonitorState,
    onConnect: () -> Unit,
    onSearch: () -> Unit,
    onChoose: (Board) -> Unit,
    onSendCode: (Int) -> Unit,
    onCancel: () -> Unit,
    onVersionTap: () -> Unit,
    onToggleTheme: () -> Unit,
) {
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = Spacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            Modifier.widthIn(max = MaxContentWidth).fillMaxWidth().padding(vertical = Spacing.md),
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val scheme = MaterialTheme.colorScheme
            IconTile(Res.drawable.ic_terrain, scheme.surface.copy(alpha = 0.8f), scheme.primary, 40.dp)
            Text(stringResource(Res.string.app_title), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            ThemeButton(onToggleTheme)
        }
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Column(
                Modifier.verticalScroll(rememberScrollState())
                    .widthIn(max = MaxContentWidth)
                    .padding(vertical = Spacing.md),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                Text(
                    stringResource(Res.string.connect_title),
                    Modifier.semantics { heading() },
                    style = MaterialTheme.typography.headlineMedium,
                )
                BodyText(stringResource(Res.string.connect_intro))
                ConnectionCard(state, onConnect, onSearch, onChoose, onSendCode, onCancel, Modifier.padding(top = Spacing.md))
            }
        }
        VersionLabel(onVersionTap)
    }
}

private class ConnectionMessage(
    val icon: DrawableResource,
    val title: StringResource,
    val text: StringResource,
    /** Sets the color of the icon, or null for the neutral one. */
    val tone: AlertLevel?,
)

private fun messageFor(state: MonitorState): ConnectionMessage = when (state.status) {
    ConnectionStatus.SEARCHING -> if (state.foundBoards.isNotEmpty())
        ConnectionMessage(Res.drawable.ic_bluetooth_searching, Res.string.choose_title, Res.string.choose_text, AlertLevel.INFO)
    else
        ConnectionMessage(Res.drawable.ic_sync, Res.string.searching_title, Res.string.searching_text, AlertLevel.INFO)
    ConnectionStatus.CONNECTING ->
        ConnectionMessage(Res.drawable.ic_sync, Res.string.connecting_title, Res.string.connecting_text, AlertLevel.INFO)
    ConnectionStatus.CONNECTED -> if (state.codeStep != null)
        ConnectionMessage(Res.drawable.ic_lock, Res.string.code_title, Res.string.code_text, AlertLevel.INFO)
    else
        ConnectionMessage(Res.drawable.ic_sync, Res.string.waiting_title, Res.string.waiting_text, AlertLevel.INFO)
    ConnectionStatus.RECONNECTING ->
        ConnectionMessage(Res.drawable.ic_sync, Res.string.reconnecting_title, Res.string.reconnecting_text, AlertLevel.CAUTION)
    ConnectionStatus.DISCONNECTED -> when (state.error) {
        null -> ConnectionMessage(Res.drawable.ic_bluetooth, Res.string.ready_title, Res.string.ready_text, null)
        LinkError.PERMISSION_DENIED ->
            ConnectionMessage(Res.drawable.ic_lock, Res.string.permission_title, Res.string.permission_text, AlertLevel.HIGH_RISK)
        LinkError.BLUETOOTH_OFF -> ConnectionMessage(
            Res.drawable.ic_bluetooth_disabled, Res.string.bluetooth_off_title, Res.string.bluetooth_off_text, AlertLevel.HIGH_RISK,
        )
        LinkError.LOCATION_OFF -> ConnectionMessage(
            Res.drawable.ic_location_off, Res.string.location_off_title, Res.string.location_off_text, AlertLevel.HIGH_RISK,
        )
        LinkError.NOT_FOUND ->
            ConnectionMessage(Res.drawable.ic_sensors_off, Res.string.not_found_title, Res.string.not_found_text, AlertLevel.CAUTION)
        LinkError.INCOMPATIBLE -> ConnectionMessage(
            Res.drawable.ic_system_update, Res.string.incompatible_title, Res.string.incompatible_text, AlertLevel.CAUTION,
        )
        LinkError.NOT_LINKED ->
            ConnectionMessage(Res.drawable.ic_lock, Res.string.not_linked_title, Res.string.not_linked_text, AlertLevel.CAUTION)
        LinkError.FAILED ->
            ConnectionMessage(Res.drawable.ic_error, Res.string.failed_title, Res.string.failed_text, AlertLevel.CAUTION)
    }
}

@Composable
private fun ConnectionCard(
    state: MonitorState,
    onConnect: () -> Unit,
    onSearch: () -> Unit,
    onChoose: (Board) -> Unit,
    onSendCode: (Int) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier,
) {
    val message = messageFor(state)
    val colors = levelColors(message.tone)
    val busy = state.status != ConnectionStatus.DISCONNECTED
    GlassSurface(modifier.fillMaxWidth(), raised = true) {
        Column(Modifier.padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            Row(
                Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
                horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconTile(
                    message.icon, colors.container, colors.onContainer, 56.dp,
                    if (busy && state.foundBoards.isEmpty() && state.codeStep == null) Modifier.spinning() else Modifier,
                )
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.micro)) {
                    Text(stringResource(message.title), style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(message.text),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            state.board?.let { BodyText(stringResource(Res.string.your_board, it.name)) }
            state.foundBoards.forEach { board ->
                PrimaryButton(board.name, Res.drawable.ic_bluetooth, { onChoose(board) })
            }
            state.codeStep?.let { CodeForm(it, onSendCode) }
            if (busy) {
                GlassButton(stringResource(Res.string.cancel), onCancel, Modifier.fillMaxWidth())
            } else {
                PrimaryButton(
                    stringResource(if (state.error == null) Res.string.connect else Res.string.retry),
                    if (state.error == null) Res.drawable.ic_bluetooth_searching else Res.drawable.ic_refresh,
                    onConnect,
                )
                if (state.board != null) {
                    GlassButton(stringResource(Res.string.choose_other), onSearch, Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun Modifier.spinning(): Modifier {
    val angle by rememberInfiniteTransition().animateFloat(0f, -360f, infiniteRepeatable(tween(1500, easing = LinearEasing)))
    return graphicsLayer { rotationZ = angle }
}
