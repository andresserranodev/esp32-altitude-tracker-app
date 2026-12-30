package com.puzzlebench.ai.altitudtracker.ui

import altitudtracker.shared.generated.resources.*
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.puzzlebench.ai.altitudtracker.data.Board
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.roundToInt

/** Chooses the screen: connection, live values, or the details of the alert. */
@Composable
fun MonitorScreen(
    state: MonitorState,
    debugEnabled: Boolean,
    onConnect: () -> Unit,
    onSearch: () -> Unit,
    onChoose: (Board) -> Unit,
    onSendCode: (Int) -> Unit,
    onRename: (String) -> Unit,
    onDisconnect: () -> Unit,
    onSimulate: (case: Int) -> Unit,
    onVersionTap: () -> Unit,
    onToggleTheme: () -> Unit,
    startInDetails: Boolean = false,
) {
    val reading = state.reading
    val snackbar = remember { SnackbarHostState() }
    val dashboardScroll = rememberScrollState()
    var detailsOpen by rememberSaveable { mutableStateOf(startInDetails) }
    val showDetails = detailsOpen && reading != null
    val disconnect = {
        detailsOpen = false
        onDisconnect()
    }
    DebugMessage(debugEnabled, snackbar)
    NavigationBackHandler(
        rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = showDetails,
        onBackCompleted = { detailsOpen = false },
    )

    AmbientBackground(if (reading == null) MaterialTheme.colorScheme.primary else levelColors(reading.level).strong) {
        when {
            reading == null -> ConnectScreen(state, onConnect, onSearch, onChoose, onSendCode, disconnect, onVersionTap, onToggleTheme)
            showDetails -> AlertDetailsScreen(
                reading,
                connected = state.status == ConnectionStatus.CONNECTED,
                onBack = { detailsOpen = false },
                onToggleTheme = onToggleTheme,
            )
            else -> DashboardScreen(
                reading, state, debugEnabled, dashboardScroll, disconnect,
                onOpenAlert = { detailsOpen = true }, onSimulate, onRename, onVersionTap, onToggleTheme,
            )
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.TopCenter).safeDrawingPadding())
    }
}

/** Header and content that scroll over the legal notice, which is always visible. */
@Composable
fun AlertScaffold(
    scroll: ScrollState,
    header: @Composable RowScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                Modifier.widthIn(max = MaxContentWidth).padding(horizontal = Spacing.md, vertical = Spacing.md),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    content = header,
                )
                content()
            }
        }
        Disclaimer()
    }
}

/** Tells that the debug mode changed. */
@Composable
private fun DebugMessage(debugEnabled: Boolean, snackbar: SnackbarHostState) {
    var announced by remember { mutableStateOf(debugEnabled) }
    val message = stringResource(if (debugEnabled) Res.string.debug_on else Res.string.debug_off)
    LaunchedEffect(debugEnabled) {
        if (announced == debugEnabled) return@LaunchedEffect
        announced = debugEnabled
        snackbar.showSnackbar(message)
    }
}

internal fun Float.oneDecimal(): String {
    val tenths = (this * 10).roundToInt()
    return (if (tenths < 0) "-" else "") + "${abs(tenths) / 10}.${abs(tenths) % 10}"
}
