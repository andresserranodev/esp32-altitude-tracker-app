package com.puzzlebench.ai.altitudtracker

import altitudtracker.shared.generated.resources.*
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.puzzlebench.ai.altitudtracker.data.AlertLevel
import com.puzzlebench.ai.altitudtracker.data.Board
import com.puzzlebench.ai.altitudtracker.data.LinkError
import com.puzzlebench.ai.altitudtracker.data.LinkEvent
import com.puzzlebench.ai.altitudtracker.data.LinkException
import com.puzzlebench.ai.altitudtracker.data.SeaLevelAdvice
import com.puzzlebench.ai.altitudtracker.data.SensorReading
import com.puzzlebench.ai.altitudtracker.ui.theme.ThemeStore
import com.puzzlebench.ai.altitudtracker.ui.viewmodel.MonitorViewModel
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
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

        disconnect()
        text(Res.string.ready_title).assertIsDisplayed()
        assertEquals(1, link.closed)
    }

    @Test
    fun cancellingTheDisconnectAlertKeepsTheConnection() = app {
        showReading()
        openSettings()
        tap(Res.string.disconnect)
        text(Res.string.disconnect_title).assertIsDisplayed()
        text(Res.string.disconnect_text).assertIsDisplayed()
        assertEquals(0, link.closed)

        tap(Res.string.cancel)
        text(Res.string.disconnect_title).assertDoesNotExist()
        goBack()
        text(Res.string.settings_name).assertDoesNotExist()
        text("2544").assertIsDisplayed()
        assertEquals(0, link.closed)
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
            assertEquals(myBoard, boardStore.board)

            disconnect()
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
    fun theCodeNeedsFourDigitsAndClosingTheSheetCancels() {
        boardStore.board = null
        return app {
            tap(Res.string.connect)
            find(myBoard)
            tap(myBoard.name)
            send(LinkEvent.CodeNeeded(wrongCode = false))
            onNode(hasSetTextAction()).performTextReplacement("123")
            text(Res.string.code_send).assertIsNotEnabled()
            onNode(hasSetTextAction()).performTextReplacement("1234")
            text(Res.string.code_send).assertIsEnabled()

            button(Res.string.close).performClick()
            waitForIdle()
            text(Res.string.code_title).assertDoesNotExist()
            text(Res.string.ready_title).assertIsDisplayed()
            assertEquals(emptyList(), link.codes)
        }
    }

    @Test
    fun changesTheNameOfTheBoard() = app {
        showReading()
        openNameSheet()
        onNode(hasSetTextAction()).performTextReplacement("Mi sensor")
        tap(Res.string.save)
        text("Mi sensor").assertIsDisplayed()
        assertEquals("Mi sensor", boardStore.board?.name)
    }

    @Test
    fun theNameSheetNeedsANameAndAConnectionAndClosingItChangesNothing() = app {
        showReading()
        openNameSheet()
        onNode(hasSetTextAction()).performTextReplacement(" ")
        text(Res.string.save).assertIsNotEnabled()
        text(Res.string.name_empty).assertIsDisplayed()
        onNode(hasSetTextAction()).performTextReplacement("Un nombre demasiado largo")
        text(Res.string.name_full).assertIsDisplayed()
        onNode(hasSetTextAction()).performTextReplacement("Mi sensor")
        text(Res.string.save).assertIsEnabled()
        send(LinkEvent.Reconnecting)
        text(Res.string.save).assertIsNotEnabled()

        button(Res.string.close).performClick()
        waitForIdle()
        text(Res.string.save).assertDoesNotExist()
        assertEquals(myBoard, boardStore.board)
        text(Res.string.reconnecting_title).assertIsDisplayed()
        text(Res.string.settings_name).assertIsNotEnabled()
    }

    @Test
    fun saveIsNextToCancelAndBiggerAndBothAreEasyToPress() = app {
        showReading()
        openNameSheet()
        val cancel = text(Res.string.cancel).assertHasClickAction().getUnclippedBoundsInRoot()
        val save = text(Res.string.save).assertHasClickAction().getUnclippedBoundsInRoot()
        assertEquals(cancel.top, save.top)
        assertTrue(cancel.right < save.left && save.width > cancel.width, "Cancel is $cancel and Save is $save")
        val cross = button(Res.string.close).assertHasClickAction().getUnclippedBoundsInRoot()
        listOf(cancel, save, cross).forEach { assertTrue(it.height >= 48.dp && it.width >= 48.dp, "Too small: $it") }

        tap(Res.string.cancel)
        text(Res.string.save).assertDoesNotExist()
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

            goBack()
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
        openSettings()
        text(Res.string.simulate).assertDoesNotExist()
        repeat(7) { version().performClick() }
        text(Res.string.simulate).performScrollTo().assertIsOff()

        time += 2.seconds
        version().performClick()
        text(Res.string.simulate).assertDoesNotExist()
    }

    @Test
    fun theVersionOfTheConnectionScreenIsOnlyText() = app {
        version().assertIsDisplayed().assertHasNoClickAction()
        repeat(7) { version().performClick() }
        text(Res.string.debug_on).assertDoesNotExist()
        showReading()
        openSettings()
        text(Res.string.simulate).assertDoesNotExist()
    }

    @Test
    fun theDebugMessageDoesNotCoverTheBackButtonAndLeavesWithTheScreen() = app {
        showReading()
        openSettings()
        repeat(7) { version().performClick() }
        val back = button(Res.string.back).getUnclippedBoundsInRoot()
        assertTrue(text(Res.string.debug_on).assertIsDisplayed().getUnclippedBoundsInRoot().top > back.bottom)
        goBack()
        text(Res.string.debug_on).assertDoesNotExist()
    }

    @Test
    fun theSwitchStartsAndEndsTheSimulation() = app {
        showReading()
        openSettings()
        repeat(7) { version().performClick() }
        tap(Res.string.simulate)
        text(Res.string.simulate).assertIsOn()
        send(LinkEvent.Reading(reading.copy(simulatedCase = 1)))
        text(Res.string.simulate).assertIsOn()

        goBack()
        tap(Res.string.simulate_next)
        send(LinkEvent.Reading(reading.copy(simulatedCase = 2)))
        tap(Res.string.simulate_previous)
        tap(Res.string.simulate_end)

        openSettings()
        tap(Res.string.simulate)
        text(Res.string.simulate).assertIsOff()
        send(LinkEvent.Reading(reading))
        text(Res.string.simulate).assertIsOff()
        runOnIdle { assertEquals(listOf(1, 2, 1, 0, 0), link.simulated) }
    }

    @Test
    fun theSwitchGoesBackIfTheBoardDoesNotSimulate() = app {
        showReading()
        openSettings()
        repeat(7) { version().performClick() }
        tap(Res.string.simulate)
        text(Res.string.simulate).assertIsOn()
        mainClock.advanceTimeBy(6_000) // no answer
        text(Res.string.simulate).assertIsOff()

        link.simulationError = LinkException(LinkError.FAILED)
        tap(Res.string.simulate)
        text(Res.string.simulate).assertIsOff()
        text(Res.string.simulation_failed).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun changesTheThemeFromTheSettings() = app {
        showReading()
        openSettings()
        text(Res.string.settings_dark_theme).assertIsOff().performClick().assertIsOn()
        assertEquals(true, themeStore.darkTheme)
    }

    @Test
    fun startsWithTheSavedTheme() {
        themeStore.darkTheme = true
        return app {
            showReading()
            openSettings()
            text(Res.string.settings_dark_theme).assertIsOn()
        }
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

    private suspend fun ComposeUiTest.openSettings() {
        button(Res.string.settings).performScrollToIfNeeded().performClick()
        waitForIdle()
    }

    private suspend fun ComposeUiTest.goBack() {
        button(Res.string.back).performClick()
        waitForIdle()
    }

    private suspend fun ComposeUiTest.disconnect() {
        openSettings()
        tap(Res.string.disconnect)
        onNode(hasText(getString(Res.string.disconnect)) and hasAnyAncestor(isDialog())).performClick()
        waitForIdle()
    }

    private suspend fun ComposeUiTest.openNameSheet() {
        openSettings()
        tap(Res.string.settings_name)
        text(Res.string.rename).assertIsDisplayed()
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
