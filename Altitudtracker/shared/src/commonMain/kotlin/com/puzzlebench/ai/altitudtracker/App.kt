package com.puzzlebench.ai.altitudtracker

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.puzzlebench.ai.altitudtracker.data.rememberBoardStore
import com.puzzlebench.ai.altitudtracker.platform.rememberBluetoothPermissionRequest
import com.puzzlebench.ai.altitudtracker.ui.MonitorScreen
import com.puzzlebench.ai.altitudtracker.ui.randomNotice
import com.puzzlebench.ai.altitudtracker.ui.theme.AppTheme
import com.puzzlebench.ai.altitudtracker.ui.theme.SystemBarsTheme
import com.puzzlebench.ai.altitudtracker.ui.theme.ThemeStore
import com.puzzlebench.ai.altitudtracker.ui.theme.nextThemeChoice
import com.puzzlebench.ai.altitudtracker.ui.theme.rememberThemeStore
import com.puzzlebench.ai.altitudtracker.ui.viewmodel.MonitorViewModel

@Composable
fun App(
    viewModel: MonitorViewModel = rememberMonitorViewModel(),
    themeStore: ThemeStore = rememberThemeStore(),
    showsNoticeAgain: () -> Boolean = ::randomNotice,
    // The iOS tests replace it: they have no application window.
    systemBars: @Composable (
        choice: Boolean?,
        darkTheme: Boolean,
    ) -> Unit = { choice, dark -> SystemBarsTheme(choice, dark) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val debugEnabled by viewModel.debugEnabled.collectAsStateWithLifecycle()
    val connect = rememberBluetoothPermissionRequest { granted ->
        if (granted) viewModel.connect() else viewModel.onPermissionDenied()
    }
    val search = rememberBluetoothPermissionRequest { granted ->
        if (granted) viewModel.search() else viewModel.onPermissionDenied()
    }
    var themeChoice by remember(themeStore) { mutableStateOf(themeStore.darkTheme) }
    val darkTheme = themeChoice ?: isSystemInDarkTheme()

    systemBars(themeChoice, darkTheme)
    AppTheme(darkTheme) {
        MonitorScreen(
            state = state,
            debugEnabled = debugEnabled,
            onConnect = connect,
            onSearch = search,
            onChoose = viewModel::choose,
            onSendCode = viewModel::sendCode,
            onRename = viewModel::rename,
            onDisconnect = viewModel::disconnect,
            onSimulate = viewModel::simulate,
            onRecordNight = viewModel::recordNight,
            onDeleteNight = viewModel::deleteNight,
            onChangeNightDate = viewModel::changeNightDate,
            onVersionTap = viewModel::onVersionTap,
            showsNoticeAgain = showsNoticeAgain,
            onToggleTheme = {
                themeChoice = nextThemeChoice(darkTheme, themeStore.isPhoneDark())
                themeStore.darkTheme = themeChoice
            },
        )
    }
}

@Composable
private fun rememberMonitorViewModel(): MonitorViewModel {
    val boardStore = rememberBoardStore()
    return viewModel { MonitorViewModel(boardStore) }
}
