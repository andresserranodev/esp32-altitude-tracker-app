package com.puzzlebench.ai.altitudtracker.ui.connect

import altitudtracker.shared.generated.resources.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.puzzlebench.ai.altitudtracker.data.Board
import com.puzzlebench.ai.altitudtracker.ui.components.BodyText
import com.puzzlebench.ai.altitudtracker.ui.components.IconTile
import com.puzzlebench.ai.altitudtracker.ui.components.MaxContentWidth
import com.puzzlebench.ai.altitudtracker.ui.components.VersionLabel
import com.puzzlebench.ai.altitudtracker.ui.components.behindSheet
import com.puzzlebench.ai.altitudtracker.ui.theme.Spacing
import com.puzzlebench.ai.altitudtracker.ui.viewmodel.MonitorState
import org.jetbrains.compose.resources.stringResource

private val MinSceneHeight = 112.dp

@Composable
fun ConnectScreen(
    state: MonitorState,
    onConnect: () -> Unit,
    onSearch: () -> Unit,
    onChoose: (Board) -> Unit,
    onSendCode: (Int) -> Unit,
    onCancel: () -> Unit,
) {
    val askingCode = state.codeStep != null
    Column(
        // The keyboard only covers this screen: it belongs to the sheet with the code.
        Modifier.fillMaxSize()
            .windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout))
            .padding(horizontal = Spacing.lg)
            .behindSheet(askingCode),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            Modifier.widthIn(max = MaxContentWidth).fillMaxWidth().padding(vertical = Spacing.md),
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val scheme = MaterialTheme.colorScheme
            IconTile(Res.drawable.ic_terrain, scheme.surface.copy(alpha = 0.8f), scheme.primary, 40.dp)
            Text(
                stringResource(Res.string.app_title),
                Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
            )
        }
        // The most useful comes first, because with large text only the start fits: what to do now, and
        // then what the app is for. The main button stays in view below, without scrolling.
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            val viewport = maxHeight
            Box(Modifier.verticalScroll(rememberScrollState()).widthIn(max = MaxContentWidth)) {
                TopIfItFits(viewport, MinSceneHeight, top = {
                    BuddyScene(playing = state.error == null, Modifier.padding(bottom = Spacing.md))
                }) {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                        Text(
                            stringResource(Res.string.connect_title),
                            Modifier.semantics { heading() },
                            style = MaterialTheme.typography.headlineMedium,
                        )
                        ConnectionCard(state, onSearch, onChoose)
                        BodyText(stringResource(Res.string.connect_intro))
                        VersionLabel()
                    }
                }
            }
        }
        MainButton(state, onConnect, onCancel, Modifier.widthIn(max = MaxContentWidth).padding(vertical = Spacing.md))
    }
    CodeSheet(state.codeStep, state.board?.name, onSendCode, onCancel)
}
