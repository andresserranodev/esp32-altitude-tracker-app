package com.puzzlebench.ai.altitudtracker

import androidx.compose.runtime.Composable
import com.puzzlebench.ai.altitudtracker.data.AlertLevel
import com.puzzlebench.ai.altitudtracker.data.Board
import com.puzzlebench.ai.altitudtracker.data.LinkError
import com.puzzlebench.ai.altitudtracker.data.Night
import com.puzzlebench.ai.altitudtracker.data.SeaLevelAdvice
import com.puzzlebench.ai.altitudtracker.data.SensorReading
import com.puzzlebench.ai.altitudtracker.platform.utcOffset
import com.puzzlebench.ai.altitudtracker.ui.MonitorScreen
import com.puzzlebench.ai.altitudtracker.ui.Page
import com.puzzlebench.ai.altitudtracker.ui.connect.BuddyScene
import com.puzzlebench.ai.altitudtracker.ui.history.DeleteNightAlert
import com.puzzlebench.ai.altitudtracker.ui.history.LevelSheet
import com.puzzlebench.ai.altitudtracker.ui.history.NightDates
import com.puzzlebench.ai.altitudtracker.ui.history.NightSheet
import com.puzzlebench.ai.altitudtracker.ui.settings.DisconnectAlert
import com.puzzlebench.ai.altitudtracker.ui.settings.NameSheet
import com.puzzlebench.ai.altitudtracker.ui.theme.AppTheme
import com.puzzlebench.ai.altitudtracker.ui.viewmodel.CodeStep
import com.puzzlebench.ai.altitudtracker.ui.viewmodel.ConnectionStatus
import com.puzzlebench.ai.altitudtracker.ui.viewmodel.MonitorState
import com.puzzlebench.ai.altitudtracker.ui.viewmodel.NightRequest

private val home = SensorReading(
    temperatureCelsius = 24.9f, altitude = 2544, pressureHpa = 748.4f, level = AlertLevel.INFO,
    suggestRestNight = false, advice = SeaLevelAdvice.NONE, originAltitude = 2541, maxAltitude = 2552,
    sleepAltitude = 2550, accumulatedAscent = 0, nightsAbove2500 = 1, nightOverdue = false, simulatedCase = null,
)
private val vetas = home.copy(
    altitude = 3350, pressureHpa = 677.0f, level = AlertLevel.CAUTION, advice = SeaLevelAdvice.MODERATE_HIGH,
    originAltitude = 2, maxAltitude = 3350, sleepAltitude = 3350, accumulatedAscent = 350, nightsAbove2500 = 0,
    simulatedCase = 5,
)
private val camp = home.copy(
    temperatureCelsius = -10.5f, altitude = 4900, pressureHpa = 554.3f, level = AlertLevel.HIGH_RISK,
    suggestRestNight = true, originAltitude = 2800, maxAltitude = 4900, sleepAltitude = 4900, accumulatedAscent = 1900,
)

private val board = Board("1", "AT-Buddy-F2A")

/** The theme follows the one of each preview. */
@Composable
private fun Screen(state: MonitorState, debugEnabled: Boolean = false, page: Page = Page.READINGS) = AppTheme {
    MonitorScreen(
        state,
        debugEnabled,
        onConnect = {},
        onSearch = {},
        onChoose = {},
        onSendCode = {},
        onRename = {},
        onDisconnect = {},
        onSimulate = {},
        onRecordNight = {},
        onDeleteNight = {},
        onChangeNightDate = { _, _ -> },
        onVersionTap = {},
        onToggleTheme = {},
        startPage = page,
    )
}

// Connection

@ScreenPreviews
@Composable
fun ConnectPreview() = Screen(MonitorState())

@ThemePreviews
@Composable
fun ConnectKnownBoardPreview() = Screen(MonitorState(board = board))

@ThemePreviews
@Composable
fun SearchingPreview() = Screen(MonitorState(ConnectionStatus.SEARCHING))

@ThemePreviews
@Composable
fun ChoosePreview() = Screen(
    MonitorState(ConnectionStatus.SEARCHING, foundBoards = listOf(board, Board("2", "AT-Buddy-1C4"))),
)

@ThemePreviews
@Composable
fun NotFoundPreview() = Screen(MonitorState(error = LinkError.NOT_FOUND, board = board))

@ThemePreviews
@Composable
fun BuddyScenePreview() = AppTheme { BuddyScene(playing = true) }

// Code

@ScreenPreviews
@Composable
fun CodePreview() = Screen(MonitorState(ConnectionStatus.CONNECTED, board = board, codeStep = CodeStep.NEEDED))

@ScreenPreviews
@Composable
fun WrongCodePreview() = Screen(MonitorState(ConnectionStatus.CONNECTED, board = board, codeStep = CodeStep.WRONG))

@ThemePreviews
@Composable
fun CheckingCodePreview() =
    Screen(MonitorState(ConnectionStatus.CONNECTED, board = board, codeStep = CodeStep.CHECKING))

// Readings

@ScreenPreviews
@Composable
fun HomePreview() = Screen(MonitorState(ConnectionStatus.CONNECTED, home, board = board))

@ThemePreviews
@Composable
fun CautionPreview() = Screen(MonitorState(ConnectionStatus.CONNECTED, vetas.copy(simulatedCase = null), board = board))

@WholeContentPreviews
@Composable
fun DebugPreview() = Screen(MonitorState(ConnectionStatus.CONNECTED, vetas, board = board), debugEnabled = true)

@WholeContentPreviews
@Composable
fun CampReconnectingPreview() = Screen(MonitorState(ConnectionStatus.RECONNECTING, camp, board = board))

// Alert details

@ScreenPreviews
@Composable
fun CampDetailsPreview() = Screen(MonitorState(ConnectionStatus.CONNECTED, camp, board = board), page = Page.ALERT)

@WholeContentPreviews
@Composable
fun SeaLevelTripDetailsPreview() = Screen(
    MonitorState(ConnectionStatus.CONNECTED, vetas.copy(simulatedCase = null), board = board),
    page = Page.ALERT,
)

// History

private fun nightsAgo(days: Int, peak: Int, sleep: Int, origin: Int, level: AlertLevel, fromApp: Boolean = false) =
    Night(System.currentTimeMillis() / 1000 - days * 86_400L, sleep, peak, origin, level, fromApp)

private val trip = listOf(
    nightsAgo(1, 2590, 2541, 2310, AlertLevel.INFO),
    nightsAgo(2, 2680, 2310, 2560, AlertLevel.INFO, fromApp = true),
    nightsAgo(3, 2740, 2560, 1940, AlertLevel.INFO),
    nightsAgo(4, 2290, 1940, 1520, AlertLevel.OK),
    nightsAgo(5, 1860, 1520, 1180, AlertLevel.OK),
    nightsAgo(6, 1420, 1180, 1010, AlertLevel.OK).copy(recordedAt = null),
)

@ScreenPreviews
@WholeContentPreviews
@Composable
fun HistoryPreview() =
    Screen(MonitorState(ConnectionStatus.CONNECTED, home, board = board, nights = trip), page = Page.HISTORY)

@WholeContentPreviews
@Composable
fun HistoryRecordedPreview() = Screen(
    MonitorState(
        ConnectionStatus.CONNECTED,
        home,
        board = board,
        nights = listOf(nightsAgo(0, 2612, 2541, 2541, AlertLevel.INFO, fromApp = true)) + trip,
    ),
    page = Page.HISTORY,
)

@WholeContentPreviews
@Composable
fun HistoryCampFailedPreview() = Screen(
    MonitorState(
        ConnectionStatus.CONNECTED,
        camp,
        board = board,
        nightRequest = NightRequest.FAILED,
        nights = listOf(nightsAgo(1, 3650, 2800, 2541, AlertLevel.CAUTION)) + trip,
    ),
    page = Page.HISTORY,
)

@WholeContentPreviews
@Composable
fun HistoryMissingDatePreview() = Screen(
    MonitorState(ConnectionStatus.CONNECTED, home, board = board, nights = trip.takeLast(1)),
    page = Page.HISTORY,
)

@ThemePreviews
@Composable
fun HistoryEmptyPreview() =
    Screen(MonitorState(ConnectionStatus.CONNECTED, home, board = board, nights = emptyList()), page = Page.HISTORY)

@ScreenPreviews
@Composable
fun LevelPreview() {
    HistoryPreview()
    AppTheme { LevelSheet(open = true, AlertLevel.INFO, onClose = {}) }
}

@Composable
private fun NightSheetSample(position: Int) {
    HistoryPreview()
    val dates = NightDates(System.currentTimeMillis() / 1000, ::utcOffset)
    AppTheme {
        NightSheet(
            open = true, trip[position], dates.choices(trip, position), dates, canSave = true, canDelete = true,
            onSave = {}, onDelete = {}, onClose = {},
        )
    }
}

@ScreenPreviews
@Composable
fun NightDatePreview() = NightSheetSample(trip.lastIndex)

@ScreenPreviews
@Composable
fun NightEditPreview() = NightSheetSample(0)

@ScreenPreviews
@Composable
fun NightDeletePreview() {
    HistoryPreview()
    AppTheme { DeleteNightAlert(trip.first(), canDelete = true, onDelete = {}, onCancel = {}) }
}

// Settings

@ScreenPreviews
@Composable
fun SettingsPreview() = Screen(MonitorState(ConnectionStatus.CONNECTED, home, board = board), page = Page.SETTINGS)

@ThemePreviews
@Composable
fun SettingsReconnectingPreview() =
    Screen(MonitorState(ConnectionStatus.RECONNECTING, home, board = board), page = Page.SETTINGS)

@ScreenPreviews
@Composable
fun SettingsDebugPreview() =
    Screen(MonitorState(ConnectionStatus.CONNECTED, vetas, board = board), debugEnabled = true, page = Page.SETTINGS)

@ScreenPreviews
@Composable
fun NamePreview() {
    SettingsPreview()
    AppTheme { NameSheet(open = true, board.name, connected = true, onRename = {}, onClose = {}) }
}

@ScreenPreviews
@Composable
fun DisconnectPreview() {
    SettingsPreview()
    AppTheme { DisconnectAlert(onDisconnect = {}, onCancel = {}) }
}
