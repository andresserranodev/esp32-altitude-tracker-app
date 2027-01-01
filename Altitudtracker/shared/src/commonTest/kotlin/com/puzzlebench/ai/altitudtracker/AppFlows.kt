package com.puzzlebench.ai.altitudtracker

import altitudtracker.shared.generated.resources.*
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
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
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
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
import com.puzzlebench.ai.altitudtracker.data.Night
import com.puzzlebench.ai.altitudtracker.data.SeaLevelAdvice
import com.puzzlebench.ai.altitudtracker.data.SensorReading
import com.puzzlebench.ai.altitudtracker.ui.theme.ThemeStore
import com.puzzlebench.ai.altitudtracker.ui.viewmodel.MonitorViewModel
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Clock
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
    private var noticeComesBack = false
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
    fun theNoticeStaysClosedUntilItComesBack() = app {
        showReading()
        tapDescription(Res.string.notice_close)
        text(Res.string.disclaimer).assertDoesNotExist()
        send(LinkEvent.Reading(reading.copy(altitude = 2600)))
        tap(Res.string.open_history)
        text(Res.string.disclaimer).assertDoesNotExist()
        goBack()
        openSettings() // it is always here
        text(Res.string.disclaimer).performScrollTo().assertIsDisplayed()
        goBack()
        text(Res.string.disclaimer).assertDoesNotExist()

        noticeComesBack = true
        tap(Res.string.open_history)
        text(Res.string.disclaimer).assertIsDisplayed()
        tapDescription(Res.string.notice_close)
        text(Res.string.disclaimer).assertDoesNotExist()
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
    fun recordsTheNightAndUndoesIt() = app {
        val before = night(hoursAgo = 24, sleep = 2310).copy(fromApp = false)
        showReading()
        tap(Res.string.open_history)
        text(Res.string.history_loading).performScrollTo().assertIsDisplayed()
        text(getString(Res.string.record_at, 2544)).assertIsNotEnabled()
        send(LinkEvent.History(listOf(before)))
        text("2310 m").performScrollTo().assertIsDisplayed()
        // Only the recorded night has a card. Today is in the chart.
        onAllNodesWithText(getString(Res.string.log_sleep)).assertCountEquals(1)
        text(Res.string.day_peak).assertExists()
        text(Res.string.disclaimer).assertIsDisplayed()

        tap(getString(Res.string.record_at, 2544))
        assertEquals(1, link.recordedNights)
        text(Res.string.record_sending).assertIsNotEnabled()
        send(LinkEvent.History(listOf(night(hoursAgo = 0, sleep = 2543), before)))
        text(getString(Res.string.recorded_at, 2543)).performScrollTo().assertIsDisplayed()
        text(Res.string.recorded_from_app).performScrollTo().assertIsDisplayed()
        // The same night cannot be recorded twice.
        text(getString(Res.string.record_at, 2544)).assertDoesNotExist()

        tap(Res.string.record_undo)
        assertEquals(emptyList(), link.deletedNights)
        tap(Res.string.delete)
        assertEquals(listOf(0), link.deletedNights)
        send(LinkEvent.History(listOf(before)))
        text(getString(Res.string.record_at, 2544)).performScrollTo().assertIsEnabled()
        goBack()
        text("2544").assertIsDisplayed()
    }

    @Test
    fun explainsWhyTheNightWasNotRecorded() = app {
        showReading()
        tap(Res.string.open_history)
        send(LinkEvent.History(emptyList()))
        text(Res.string.history_empty).performScrollTo().assertIsDisplayed()
        text(Res.string.day_peak).assertDoesNotExist()
        text(Res.string.log_sleep).assertDoesNotExist()
        tap(getString(Res.string.record_at, 2544))
        send(LinkEvent.NightRejected)
        text(Res.string.record_failed).performScrollTo().assertIsDisplayed()

        send(LinkEvent.Reading(reading.copy(altitude = null, level = null)))
        text(Res.string.record).assertIsNotEnabled()
        send(LinkEvent.Reading(reading.copy(simulatedCase = 1)))
        text(Res.string.record).assertIsNotEnabled()
        text(Res.string.record_simulated).performScrollTo().assertIsDisplayed()
        send(LinkEvent.Reading(reading))
        send(LinkEvent.Reconnecting)
        text(getString(Res.string.record_at, 2544)).assertIsNotEnabled()
        text(Res.string.old_data).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun showsTheNightsWithoutADate() = app {
        showReading()
        tap(Res.string.open_history)
        send(LinkEvent.History(listOf(night(hoursAgo = 0, sleep = 2310).copy(recordedAt = null, fromApp = false))))
        text(Res.string.date_unknown).performScrollTo().assertIsDisplayed()
        text(Res.string.recorded_from_board).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun addsTheMissingDateOfANight() = app {
        val undated = night(hoursAgo = 0, sleep = 2310).copy(recordedAt = null)
        showReading()
        tap(Res.string.open_history)
        send(LinkEvent.History(listOf(night(hoursAgo = 24, sleep = 2560), undated)))
        text(Res.string.date_missing).performScrollTo().assertIsDisplayed()
        tap(Res.string.date_add)
        text(getString(Res.string.date_text, 2310)).assertIsDisplayed()
        text(Res.string.date_save).assertIsNotEnabled()
        onAllNodes(isSelectable() and isEnabled() and hasAnyAncestor(isSelectableGroup())).onFirst().performClick()
        tap(Res.string.date_save)
        val (position, recordedAt) = link.newDates.single()
        assertEquals(1, position)
        text(getString(Res.string.date_text, 2310)).assertDoesNotExist()

        send(LinkEvent.NightRejected)
        text(Res.string.edit_failed).performScrollTo().assertIsDisplayed()
        text(Res.string.record_failed).assertDoesNotExist()
        send(LinkEvent.History(listOf(night(hoursAgo = 24, sleep = 2560), undated.copy(recordedAt = recordedAt))))
        text(Res.string.edit_failed).assertDoesNotExist()
        text(Res.string.date_unknown).assertDoesNotExist()
        text(Res.string.date_add).assertDoesNotExist()
    }

    @Test
    fun deletesANightOnlyAfterConfirming() = app {
        val nights = listOf(night(hoursAgo = 24, sleep = 2560), night(hoursAgo = 48, sleep = 2310))
        showReading()
        tap(Res.string.open_history)
        send(LinkEvent.History(nights))
        openSecondNight()
        text(Res.string.night_edit).assertIsDisplayed()
        tap(Res.string.night_delete)
        text(Res.string.delete_title).assertIsDisplayed()
        tap(Res.string.cancel)
        text(Res.string.delete_title).assertDoesNotExist()
        assertEquals(emptyList(), link.deletedNights)

        openSecondNight()
        tap(Res.string.night_delete)
        tap(Res.string.delete)
        assertEquals(listOf(1), link.deletedNights)
        send(LinkEvent.History(nights.take(1)))
        text("2310 m").assertDoesNotExist()
    }

    @Test
    fun aSimulationAllowsToChangeADateButNotToDelete() = app {
        showReading()
        tap(Res.string.open_history)
        send(LinkEvent.History(listOf(night(hoursAgo = 24, sleep = 2560), night(hoursAgo = 48, sleep = 2310))))
        send(LinkEvent.Reading(reading.copy(simulatedCase = 1)))
        openSecondNight()
        text(Res.string.night_delete).assertIsNotEnabled()
        // Any date of the month before is older than both nights.
        tapDescription(Res.string.month_previous)
        onAllNodes(isSelectable() and isEnabled() and hasAnyAncestor(isSelectableGroup())).onFirst().performClick()
        tap(Res.string.date_save)
        val (position, recordedAt) = link.newDates.single()
        assertEquals(1, position)
        assertTrue(recordedAt < Clock.System.now().epochSeconds - 48 * 3600L)
        assertFalse(link.datesInAnyOrder)
    }

    @Test
    fun theDebugModeAllowsAnyPastDate() = app {
        showReading()
        openSettings()
        repeat(7) { version().performClick() }
        goBack()
        tap(Res.string.open_history)
        // Both nights are from today, so without the debug mode the newest one could only be from today.
        send(LinkEvent.History(listOf(night(hoursAgo = 0, sleep = 2560), night(hoursAgo = 0, sleep = 2310))))
        onAllNodesWithContentDescription(getString(Res.string.night_edit_of, ""), substring = true).onFirst()
            .performScrollTo().performClick()
        waitForIdle()
        tapDescription(Res.string.month_previous)
        onAllNodes(isSelectable() and isEnabled() and hasAnyAncestor(isSelectableGroup())).onFirst().performClick()
        tap(Res.string.date_save)
        assertEquals(0, link.newDates.single().first)
        assertTrue(link.datesInAnyOrder)
    }

    private suspend fun ComposeUiTest.tapDescription(name: StringResource) {
        onNodeWithContentDescription(getString(name)).performClick()
        waitForIdle()
    }

    private suspend fun ComposeUiTest.openSecondNight() {
        onAllNodesWithContentDescription(getString(Res.string.night_edit_of, ""), substring = true)[1]
            .performScrollTo().performClick()
        waitForIdle()
    }

    @Test
    fun theLevelOfADayExplainsItself() = app {
        showReading()
        tap(Res.string.open_history)
        send(LinkEvent.History(listOf(night(hoursAgo = 24, sleep = 3600).copy(level = AlertLevel.CAUTION))))
        tap(Res.string.level_3_title)
        text(Res.string.level_3_message).assertIsDisplayed()
        tap(Res.string.understood)
        text(Res.string.level_3_message).assertDoesNotExist()
        text(Res.string.daily_log).performScrollTo().assertIsDisplayed()
    }

    private fun night(hoursAgo: Int, sleep: Int) = Night(
        recordedAt = Clock.System.now().epochSeconds - hoursAgo * 3600L,
        sleepAltitude = sleep,
        maxAltitude = 2612,
        originAltitude = 2180,
        level = AlertLevel.INFO,
        fromApp = true,
    )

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
        setContent {
            App(MonitorViewModel(boardStore, link, time), themeStore, { noticeComesBack }, systemBars = { _, _ -> })
        }
        steps()
    }

    protected suspend fun ComposeUiTest.showReading(first: SensorReading = reading) {
        tap(Res.string.connect)
        send(LinkEvent.Connected)
        send(LinkEvent.Reading(first))
    }

    private fun isSelectableGroup() = SemanticsMatcher.keyIsDefined(SemanticsProperties.SelectableGroup)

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
