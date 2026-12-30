package com.puzzlebench.ai.altitudtracker

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.puzzlebench.ai.altitudtracker.data.AlertLevel
import com.puzzlebench.ai.altitudtracker.data.Board
import com.puzzlebench.ai.altitudtracker.data.LinkError
import com.puzzlebench.ai.altitudtracker.data.SeaLevelAdvice
import com.puzzlebench.ai.altitudtracker.data.SensorReading
import com.puzzlebench.ai.altitudtracker.ui.AppTheme
import com.puzzlebench.ai.altitudtracker.ui.CodeStep
import com.puzzlebench.ai.altitudtracker.ui.ConnectionStatus
import com.puzzlebench.ai.altitudtracker.ui.MonitorScreen
import com.puzzlebench.ai.altitudtracker.ui.MonitorState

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

@Composable
private fun Screen(state: MonitorState, debugEnabled: Boolean = false, details: Boolean = false, dark: Boolean = false) =
    AppTheme(dark) {
        MonitorScreen(
            state, debugEnabled, onConnect = {}, onSearch = {}, onChoose = {}, onSendCode = {}, onRename = {}, onDisconnect = {}, onSimulate = {}, onVersionTap = {}, onToggleTheme = {},
            startInDetails = details,
        )
    }

@Preview(locale = "es")
@Composable
fun ConnectPreview() = Screen(MonitorState())

@Preview
@Composable
fun SearchingDarkPreview() = Screen(MonitorState(ConnectionStatus.SEARCHING), dark = true)

@Preview(locale = "es")
@Composable
fun ChoosePreview() = Screen(
    MonitorState(
        ConnectionStatus.SEARCHING,
        foundBoards = listOf(Board("1", "Altitud Tracker-F2A"), Board("2", "Altitud Tracker-1C4")),
    ),
)

@Preview(locale = "es")
@Composable
fun CodePreview() = Screen(MonitorState(ConnectionStatus.CONNECTED, codeStep = CodeStep.WRONG))

@Preview(locale = "es")
@Composable
fun NotFoundPreview() = Screen(MonitorState(error = LinkError.NOT_FOUND))

@Preview(locale = "es")
@Composable
fun HomePreview() = Screen(MonitorState(ConnectionStatus.CONNECTED, home))

@Preview
@Composable
fun CautionDarkPreview() = Screen(MonitorState(ConnectionStatus.CONNECTED, vetas.copy(simulatedCase = null)), dark = true)

@Preview(locale = "es", heightDp = 1100)
@Composable
fun DebugPreview() = Screen(MonitorState(ConnectionStatus.CONNECTED, vetas), debugEnabled = true)

@Preview(locale = "es", heightDp = 1500)
@Composable
fun SeaLevelTripDetailsPreview() =
    Screen(MonitorState(ConnectionStatus.CONNECTED, vetas.copy(simulatedCase = null)), details = true)

@Preview(heightDp = 1000)
@Composable
fun CampReconnectingPreview() = Screen(MonitorState(ConnectionStatus.RECONNECTING, camp), dark = true)

@Preview
@Composable
fun CampDetailsPreview() = Screen(MonitorState(ConnectionStatus.CONNECTED, camp), details = true, dark = true)
