package com.puzzlebench.ai.altitudtracker.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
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
import com.puzzlebench.ai.altitudtracker.data.Night
import com.puzzlebench.ai.altitudtracker.ui.alert.AlertDetailsScreen
import com.puzzlebench.ai.altitudtracker.ui.components.AmbientBackground
import com.puzzlebench.ai.altitudtracker.ui.connect.ConnectScreen
import com.puzzlebench.ai.altitudtracker.ui.dashboard.DashboardScreen
import com.puzzlebench.ai.altitudtracker.ui.history.HistoryScreen
import com.puzzlebench.ai.altitudtracker.ui.settings.SettingsScreen
import com.puzzlebench.ai.altitudtracker.ui.theme.levelColors
import com.puzzlebench.ai.altitudtracker.ui.viewmodel.ConnectionStatus
import com.puzzlebench.ai.altitudtracker.ui.viewmodel.MonitorState
import kotlin.random.Random

private const val PAGE_CHANGE_MS = 300

/** One of this many screens shows the legal notice again. */
private const val SCREENS_PER_NOTICE = 4

fun randomNotice() = Random.nextInt(SCREENS_PER_NOTICE) == 0

/** Screens that open over the readings. */
enum class Page { READINGS, ALERT, HISTORY, SETTINGS }

/** What is on the screen. While it leaves, it keeps its last [state]. A null [page] is the connection. */
private data class Shown(val page: Page?, val state: MonitorState)

/** Chooses the screen: connection, live values, the details of the alert, the history or the settings. */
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
    onRecordNight: () -> Unit,
    onDeleteNight: (Night) -> Unit,
    onChangeNightDate: (night: Night, recordedAt: Long) -> Unit,
    onVersionTap: () -> Unit,
    onToggleTheme: () -> Unit,
    showsNoticeAgain: () -> Boolean = ::randomNotice,
    startPage: Page = Page.READINGS,
) {
    val hasReading = state.reading != null
    val snackbar = remember { SnackbarHostState() }
    val dashboardScroll = rememberScrollState()
    var page by rememberSaveable { mutableStateOf(startPage) }
    val shownPage = page.takeIf { hasReading }
    val goBack = { page = Page.READINGS }
    // The next connection starts with the readings.
    LaunchedEffect(hasReading) { if (!hasReading) goBack() }
    // The legal notice is there when the app starts. Once closed, it comes back by chance with another screen.
    var noticeOpen by rememberSaveable { mutableStateOf(true) }
    LaunchedEffect(shownPage) { if (shownPage != null && !noticeOpen) noticeOpen = showsNoticeAgain() }
    val closeNotice = { noticeOpen = false }.takeIf { noticeOpen }
    DebugMessage(debugEnabled, snackbar)
    // The message must not cover the legal notice of the next screen.
    LaunchedEffect(shownPage) { snackbar.currentSnackbarData?.dismiss() }
    NavigationBackHandler(
        rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = hasReading && page != Page.READINGS,
        onBackCompleted = goBack,
    )

    AmbientBackground(state.reading?.let { levelColors(it.level).strong } ?: MaterialTheme.colorScheme.primary) {
        AnimatedContent(
            Shown(shownPage, state),
            transitionSpec = { pageChange(initialState.page, targetState.page) },
            contentKey = { it.page },
        ) { shown ->
            val reading = shown.state.reading
            when {
                shown.page == null || reading == null -> ConnectScreen(
                    shown.state,
                    onConnect,
                    onSearch,
                    onChoose,
                    onSendCode,
                    onDisconnect,
                )

                shown.page == Page.ALERT -> AlertDetailsScreen(
                    reading,
                    connected = shown.state.status == ConnectionStatus.CONNECTED,
                    onCloseNotice = closeNotice,
                    onBack = goBack,
                )

                shown.page == Page.HISTORY -> HistoryScreen(
                    reading,
                    shown.state,
                    debugEnabled,
                    closeNotice,
                    goBack,
                    onRecordNight,
                    onDeleteNight,
                    onChangeNightDate,
                )

                shown.page == Page.SETTINGS -> SettingsScreen(
                    shown.state,
                    debugEnabled,
                    goBack,
                    onRename,
                    onDisconnect,
                    onSimulate,
                    onToggleTheme,
                    onVersionTap,
                )

                else -> DashboardScreen(
                    reading,
                    shown.state,
                    dashboardScroll,
                    closeNotice,
                    onOpenAlert = { page = Page.ALERT },
                    onOpenHistory = { page = Page.HISTORY },
                    onOpenSettings = { page = Page.SETTINGS },
                    onSimulate,
                )
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).safeDrawingPadding())
    }
}

/** A page comes in from the end and leaves the same way. Connecting and disconnecting only fade. */
private fun AnimatedContentTransitionScope<Shown>.pageChange(from: Page?, to: Page?): ContentTransform {
    val fade = fadeIn(tween(PAGE_CHANGE_MS)) togetherWith fadeOut(tween(PAGE_CHANGE_MS))
    if (from == null || to == null) return fade
    val side = if (to == Page.READINGS) SlideDirection.End else SlideDirection.Start
    return (slideIntoContainer(side, tween(PAGE_CHANGE_MS)) + fadeIn(tween(PAGE_CHANGE_MS))) togetherWith
        (slideOutOfContainer(side, tween(PAGE_CHANGE_MS)) + fadeOut(tween(PAGE_CHANGE_MS)))
}
