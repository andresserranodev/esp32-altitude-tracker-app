package com.puzzlebench.ai.altitudtracker.ui.connect

import altitudtracker.shared.generated.resources.*
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.puzzlebench.ai.altitudtracker.data.Board
import com.puzzlebench.ai.altitudtracker.ui.components.BodyText
import com.puzzlebench.ai.altitudtracker.ui.components.GlassButton
import com.puzzlebench.ai.altitudtracker.ui.components.GlassSurface
import com.puzzlebench.ai.altitudtracker.ui.components.IconTile
import com.puzzlebench.ai.altitudtracker.ui.components.PrimaryButton
import com.puzzlebench.ai.altitudtracker.ui.theme.LARGE_TEXT
import com.puzzlebench.ai.altitudtracker.ui.theme.Spacing
import com.puzzlebench.ai.altitudtracker.ui.theme.levelColors
import com.puzzlebench.ai.altitudtracker.ui.viewmodel.ConnectionStatus
import com.puzzlebench.ai.altitudtracker.ui.viewmodel.MonitorState
import org.jetbrains.compose.resources.stringResource

@Composable
fun ConnectionCard(state: MonitorState, onSearch: () -> Unit, onChoose: (Board) -> Unit) {
    val message = messageFor(state)
    val colors = levelColors(message.tone)
    val busy = state.status != ConnectionStatus.DISCONNECTED
    GlassSurface(Modifier.fillMaxWidth(), raised = true) {
        Column(Modifier.padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            Row(
                Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
                horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (LocalDensity.current.fontScale < LARGE_TEXT) {
                    IconTile(
                        message.icon,
                        colors.container,
                        colors.onContainer,
                        56.dp,
                        if (busy && state.foundBoards.isEmpty() && state.codeStep == null) {
                            Modifier.spinning()
                        } else {
                            Modifier
                        },
                    )
                }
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
            if (!busy && state.board != null) {
                GlassButton(stringResource(Res.string.choose_other), onSearch, Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun Modifier.spinning(): Modifier {
    val angle by rememberInfiniteTransition().animateFloat(
        0f,
        -360f,
        infiniteRepeatable(tween(1500, easing = LinearEasing)),
    )
    return graphicsLayer { rotationZ = angle }
}
