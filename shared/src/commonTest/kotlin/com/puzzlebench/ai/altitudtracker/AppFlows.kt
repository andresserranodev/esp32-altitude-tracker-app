package com.puzzlebench.ai.altitudtracker

import altitudtracker.shared.generated.resources.*
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import com.puzzlebench.ai.altitudtracker.data.AlertLevel
import com.puzzlebench.ai.altitudtracker.data.Board
import com.puzzlebench.ai.altitudtracker.data.LinkError
import com.puzzlebench.ai.altitudtracker.data.LinkEvent
import com.puzzlebench.ai.altitudtracker.data.LinkException
import com.puzzlebench.ai.altitudtracker.data.SeaLevelAdvice
import com.puzzlebench.ai.altitudtracker.data.SensorReading
import com.puzzlebench.ai.altitudtracker.ui.MonitorViewModel
import com.puzzlebench.ai.altitudtracker.ui.ThemeStore
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource

/**
 * Uses the whole app as a person would: taps, and checks what the screen shows. Only the Bluetooth
 * radio is replaced. Each platform runs these tests from a subclass.
 */
@OptIn(ExperimentalTestApi::class)
abstract class AppFlows {
    private val link = FakeAltitudeLink()
    private val boardStore = FakeBoardStore(myBoard)
    private val time = TestTimeSource()
    private val themeStore = object : ThemeStore {
        override var darkTheme: Boolean? = false
        override fun isPhoneDark() = false
    }

    protected val reading = SensorReading(
        temperatureCelsius = 24.9f, altitude = 2544, pressureHpa = 748.4f, level = AlertLevel.INFO,
        suggestRestNight = false, advice = SeaLevelAdvice.NONE, originAltitude = 2541, maxAltitude = 2552,
        sleepAltitude = 2550, accumulatedAscent = 0, nightsAbove2500 = 1, nightOverdue = false, simulatedCase = null,
    )

    @Test
    fun connectsAndShowsTheReadings() = app {
        tap(Res.string.connect)
        text(Res.string.searching_title).assertIsDisplayed()
        send(LinkEvent.Connecting)
        text(Res.string.connecting_title).assertIsDisplayed()
        send(LinkEvent.Connected)
        text(Res.string.waiting_text).assertIsDisplayed()

        send(LinkEvent.Reading(reading))
        listOf("2544", "24.9 °C", "748.4 hPa", "2541 m", "2552 m").forEach {
            text(it).performScrollTo().assertIsDisplayed()
        }
        text(Res.string.disclaimer).assertIsDisplayed()

        send(LinkEvent.Reading(reading.copy(altitude = 2600)))
        text("2600").performScrollTo().assertIsDisplayed()

        tap(Res.string.disconnect)
        text(Res.string.ready_title).assertIsDisplayed()
        assertEquals(1, link.closed)
    }

    @Test
    fun choosesABoardAndLaterChangesIt() {
        boardStore.board = null
        return app {
            tap(Res.string.connect)
            text(Res.string.searching_title).assertIsDisplayed()
            find(otherBoard)
            find(myBoard)
            text(Res.string.choose_title).assertIsDisplayed()
            tap(myBoard.name)
            send(LinkEvent.CodeNeeded(wrongCode = false))
            text(Res.string.code_title).assertIsDisplayed()
            typeCode("12a3-4")
            send(LinkEvent.CodeNeeded(wrongCode = true))
            text(Res.string.code_wrong).performScrollToIfNeeded().assertIsDisplayed()
            typeCode("4321")
            assertEquals(listOf(1234, 4321), link.codes)
            send(LinkEvent.Linked(myBoard.name))
            send(LinkEvent.Reading(reading))
            text(myBoard.name).performScrollTo().assertIsDisplayed()
            assertEquals(myBoard, boardStore.board)

            tap(Res.string.disconnect)
            text(myBoard.name).assertIsDisplayed()
            tap(Res.string.choose_other)
            find(otherBoard)
            tap(otherBoard.name)
            send(LinkEvent.Linked(otherBoard.name))
            send(LinkEvent.Reading(reading))
            assertEquals(otherBoard, link.connectedTo)
            assertEquals(otherBoard, boardStore.board)
        }
    }

    @Test
    fun changesTheNameOfTheBoard() = app {
        showReading()
        tap(Res.string.rename)
        onNode(hasSetTextAction()).performScrollTo().performTextReplacement("Mi sensor")
        tap(Res.string.save)
        text("Mi sensor").performScrollTo().assertIsDisplayed()
        assertEquals("Mi sensor", boardStore.board?.name)
    }

    @Test
    fun cancelsTheSearch() = app {
        tap(Res.string.connect)
        tap(Res.string.cancel)
        text(Res.string.ready_title).assertIsDisplayed()
        assertEquals(1, link.closed)
    }

    @Test
    fun explainsEveryConnectionErrorAndCanTryAgain() = app {
        val messages = mapOf(
            LinkError.PERMISSION_DENIED to Res.string.permission_text,
            LinkError.BLUETOOTH_OFF to Res.string.bluetooth_off_text,
            LinkError.LOCATION_OFF to Res.string.location_off_text,
            LinkError.NOT_FOUND to Res.string.not_found_text,
            LinkError.INCOMPATIBLE to Res.string.incompatible_text,
            LinkError.NOT_LINKED to Res.string.not_linked_text,
            LinkError.FAILED to Res.string.failed_text,
        )
        tap(Res.string.connect)
        LinkError.entries.forEach { error ->
            link.events.close(LinkException(error))
            text(messages.getValue(error)).assertIsDisplayed()
            tap(Res.string.retry)
            text(Res.string.searching_title).assertIsDisplayed()
        }
    }

    @Test
    fun keepsTheLastValuesWhileReconnectingAndSaysTheyAreNotLive() = app {
        showReading()
        send(LinkEvent.Reconnecting)
        text(Res.string.old_data).assertIsDisplayed()
        text("2544").performScrollTo().assertIsDisplayed()
        send(LinkEvent.Reading(reading))
        text(Res.string.old_data).assertDoesNotExist()
    }

    @Test
    fun showsTheNoticeWithEveryAlertAndItsDetails() = app {
        val messages = mapOf(
            AlertLevel.OK to Res.string.level_1_message,
            AlertLevel.INFO to Res.string.level_2_message,
            AlertLevel.CAUTION to Res.string.level_3_message,
            AlertLevel.HIGH_RISK to Res.string.level_4_message,
            AlertLevel.CRITICAL to Res.string.level_5_message,
        )
        showReading()
        AlertLevel.entries.forEach { level ->
            send(LinkEvent.Reading(reading.copy(level = level)))
            text(Res.string.disclaimer).assertIsDisplayed()

            tap(messages.getValue(level))
            text(Res.string.alert_details).assertIsDisplayed()
            text(messages.getValue(level)).performScrollTo().assertIsDisplayed()
            text(Res.string.advice_urgent).performScrollTo().assertIsDisplayed()
            text(Res.string.disclaimer).assertIsDisplayed()

            button(Res.string.back).performClick()
            text(Res.string.alert_details).assertDoesNotExist()
        }
    }

    @Test
    fun showsTheTripAdviceOnlyWhenTheBoardAsksForIt() = app {
        showReading()
        tap(Res.string.level_2_message)
        text(Res.string.advice_title).assertDoesNotExist()
        send(LinkEvent.Reading(reading.copy(advice = SeaLevelAdvice.MODERATE)))
        text(Res.string.advice_stages_moderate).performScrollTo().assertIsDisplayed()
        send(LinkEvent.Reading(reading.copy(advice = SeaLevelAdvice.MODERATE_HIGH)))
        text(Res.string.advice_stages_high).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun warnsAboutTheRestNightTheMissingNightAndTheMissingAltitude() = app {
        showReading(reading.copy(suggestRestNight = true, nightOverdue = true))
        text(Res.string.rest_night).performScrollTo().assertIsDisplayed()
        text(Res.string.night_overdue).performScrollTo().assertIsDisplayed()
        send(LinkEvent.Reading(reading.copy(altitude = null, pressureHpa = null, level = null)))
        text(Res.string.level_unknown_message).performScrollTo().assertIsDisplayed()
        text("2544").assertDoesNotExist()
    }

    @Test
    fun sevenTapsOnTheVersionShowTheSimulationAndOneMoreHidesIt() = app {
        showReading()
        text(Res.string.simulate).assertDoesNotExist()
        repeat(7) { version().performClick() }
        mainClock.advanceTimeBy(5_000) // the debug message covers the top of the screen for 4 seconds
        tap(Res.string.simulate)
        send(LinkEvent.Reading(reading.copy(simulatedCase = 2)))
        tap(Res.string.simulate_next)
        tap(Res.string.simulate_previous)
        tap(Res.string.simulate_end)
        runOnIdle { assertEquals(listOf(1, 3, 1, 0), link.simulated) }

        send(LinkEvent.Reading(reading))
        text(Res.string.simulate).performScrollTo().assertIsDisplayed()
        time += 2.seconds
        version().performClick()
        text(Res.string.simulate).assertDoesNotExist()
    }

    @Test
    fun changesTheThemeAndSavesIt() = app {
        button(Res.string.theme_dark).performClick()
        button(Res.string.theme_light).assertIsDisplayed()
        assertEquals(true, themeStore.darkTheme)
    }

    @Test
    fun startsWithTheSavedTheme() {
        themeStore.darkTheme = true
        return app { button(Res.string.theme_light).assertIsDisplayed() }
    }

    protected fun app(steps: suspend ComposeUiTest.() -> Unit) = runComposeUiTest {
        setContent { App(MonitorViewModel(boardStore, link, time), themeStore, systemBars = { _, _ -> }) }
        steps()
    }

    protected suspend fun ComposeUiTest.showReading(first: SensorReading = reading) {
        tap(Res.string.connect)
        send(LinkEvent.Connected)
        send(LinkEvent.Reading(first))
    }

    private fun ComposeUiTest.send(event: LinkEvent) {
        link.events.trySend(event)
        waitForIdle()
    }

    private suspend fun ComposeUiTest.typeCode(code: String) {
        onNode(hasSetTextAction()).performScrollToIfNeeded().performTextReplacement(code)
        tap(Res.string.code_send)
    }

    private fun ComposeUiTest.find(board: Board) {
        link.boards.trySend(board)
        waitForIdle()
    }

    /** Finds a part of a text. With a resource, below, the whole text must match. */
    protected fun ComposeUiTest.text(value: String): SemanticsNodeInteraction = onNodeWithText(value, substring = true)

    private suspend fun ComposeUiTest.text(resource: StringResource) = onNodeWithText(getString(resource))

    private suspend fun ComposeUiTest.button(description: StringResource) =
        onNodeWithContentDescription(getString(description))

    private suspend fun ComposeUiTest.version() = text(getString(Res.string.version, "")).performScrollToIfNeeded()

    private suspend fun ComposeUiTest.tap(resource: StringResource) {
        text(resource).performScrollToIfNeeded().performClick()
        waitForIdle()
    }

    private fun ComposeUiTest.tap(value: String) {
        text(value).performScrollToIfNeeded().performClick()
        waitForIdle()
    }

    /** The buttons of the connection card are not always inside something that scrolls. */
    private fun SemanticsNodeInteraction.performScrollToIfNeeded(): SemanticsNodeInteraction = try {
        performScrollTo()
    } catch (_: AssertionError) {
        this
    }
}
