package com.puzzlebench.ai.altitudtracker

import androidx.compose.runtime.Composable
import com.puzzlebench.ai.altitudtracker.data.AlertLevel
import com.puzzlebench.ai.altitudtracker.data.Board
import com.puzzlebench.ai.altitudtracker.data.LinkError
import com.puzzlebench.ai.altitudtracker.data.SeaLevelAdvice
import com.puzzlebench.ai.altitudtracker.data.SensorReading
import com.puzzlebench.ai.altitudtracker.ui.MonitorScreen
import com.puzzlebench.ai.altitudtracker.ui.Page
import com.puzzlebench.ai.altitudtracker.ui.connect.BuddyScene
import com.puzzlebench.ai.altitudtracker.ui.settings.DisconnectAlert
import com.puzzlebench.ai.altitudtracker.ui.settings.NameSheet
import com.puzzlebench.ai.altitudtracker.ui.theme.AppTheme
import com.puzzlebench.ai.altitudtracker.ui.viewmodel.CodeStep
import com.puzzlebench.ai.altitudtracker.ui.viewmodel.ConnectionStatus
import com.puzzlebench.ai.altitudtracker.ui.viewmodel.MonitorState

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
        state, debugEnabled, onConnect = {}, onSearch = {}, onChoose = {}, onSendCode = {}, onRename = {}, onDisconnect = {}, onSimulate = {}, onVersionTap = {}, onToggleTheme = {},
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
fun CautionPreview() =
    Screen(MonitorState(ConnectionStatus.CONNECTED, vetas.copy(simulatedCase = null), board = board))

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
    MonitorState(ConnectionStatus.CONNECTED, vetas.copy(simulatedCase = null), board = board), page = Page.ALERT,
)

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
