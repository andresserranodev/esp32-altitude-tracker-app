package com.puzzlebench.ai.altitudtracker

import com.puzzlebench.ai.altitudtracker.data.Board
import com.puzzlebench.ai.altitudtracker.data.LinkError
import com.puzzlebench.ai.altitudtracker.data.LinkEvent
import com.puzzlebench.ai.altitudtracker.data.LinkException
import com.puzzlebench.ai.altitudtracker.data.AlertLevel
import com.puzzlebench.ai.altitudtracker.data.Night
import com.puzzlebench.ai.altitudtracker.data.SensorPacket
import com.puzzlebench.ai.altitudtracker.ui.viewmodel.CodeStep
import com.puzzlebench.ai.altitudtracker.ui.viewmodel.ConnectionStatus
import com.puzzlebench.ai.altitudtracker.ui.viewmodel.MonitorState
import com.puzzlebench.ai.altitudtracker.ui.viewmodel.MonitorViewModel
import com.puzzlebench.ai.altitudtracker.ui.viewmodel.NightRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource

@OptIn(ExperimentalCoroutinesApi::class)
class MonitorViewModelTest {

    private val reading = SensorPacket.decode(ByteArray(20).also { it[0] = 1 })!!
    private val scheduler = TestCoroutineScheduler()
    private val link = FakeAltitudeLink()
    private val time = TestTimeSource()
    private val store = FakeBoardStore(myBoard)
    private val viewModel by lazy { MonitorViewModel(store, link, time) }

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher(scheduler))

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun keepsTheLastReadingWhileReconnecting() {
        viewModel.connect()
        assertEquals(ConnectionStatus.SEARCHING, viewModel.state.value.status)
        link.events.trySend(LinkEvent.Connecting)
        link.events.trySend(LinkEvent.Connected)
        link.events.trySend(LinkEvent.Reading(reading))
        assertEquals(MonitorState(ConnectionStatus.CONNECTED, reading, board = myBoard), viewModel.state.value)
        link.events.trySend(LinkEvent.Reconnecting)
        assertEquals(MonitorState(ConnectionStatus.RECONNECTING, reading, board = myBoard), viewModel.state.value)
    }

    @Test
    fun showsTheErrorAndCanTryAgain() {
        viewModel.connect()
        link.events.close(LinkException(LinkError.NOT_FOUND))
        assertEquals(MonitorState(error = LinkError.NOT_FOUND, board = myBoard), viewModel.state.value)
        viewModel.connect()
        assertEquals(MonitorState(ConnectionStatus.SEARCHING, board = myBoard), viewModel.state.value)
        assertEquals(2, link.connections)
    }

    @Test
    fun sendsTheSimulatedCaseAndReportsFailures() {
        viewModel.connect()
        link.events.trySend(LinkEvent.Reading(reading))
        viewModel.simulate(1)
        viewModel.simulate(0)
        assertEquals(listOf(1, 0), link.simulated)

        link.simulationError = LinkException(LinkError.FAILED)
        viewModel.simulate(2)
        assertEquals(
            MonitorState(ConnectionStatus.CONNECTED, reading, simulationFailed = true, board = myBoard),
            viewModel.state.value,
        )
        link.simulationError = null
        viewModel.simulate(2)
        assertEquals(MonitorState(ConnectionStatus.CONNECTED, reading, board = myBoard), viewModel.state.value)
    }

    @Test
    fun sevenTapsOnTheVersionEnableDebugAndOneMoreDisablesIt() {
        repeat(6) { viewModel.onVersionTap() }
        assertFalse(viewModel.debugEnabled.value)
        viewModel.onVersionTap()
        assertTrue(viewModel.debugEnabled.value)

        viewModel.onVersionTap() // an extra fast tap
        assertTrue(viewModel.debugEnabled.value)
        time += 2.seconds
        viewModel.onVersionTap()
        assertFalse(viewModel.debugEnabled.value)

        repeat(6) { viewModel.onVersionTap() }
        assertFalse(viewModel.debugEnabled.value)
        viewModel.onVersionTap()
        assertTrue(viewModel.debugEnabled.value)
    }

    @Test
    fun disablingDebugEndsTheSimulation() {
        viewModel.connect()
        link.events.trySend(LinkEvent.Reading(reading.copy(simulatedCase = 3)))
        repeat(7) { viewModel.onVersionTap() }
        time += 2.seconds
        viewModel.onVersionTap()
        assertEquals(listOf(0), link.simulated)
    }

    @Test
    fun disconnectingClosesTheLinkAndClearsTheData() {
        viewModel.connect()
        viewModel.connect() // a second press does not open another connection
        link.events.trySend(LinkEvent.Reading(reading))
        viewModel.disconnect()
        assertEquals(1, link.connections)
        assertEquals(1, link.closed)
        assertEquals(MonitorState(board = myBoard), viewModel.state.value)
    }

    @Test
    fun theFirstTimeThePersonChoosesTheBoardAndThePhoneRemembersIt() {
        store.board = null
        viewModel.connect()
        assertEquals(0, link.connections)
        link.boards.trySend(otherBoard.copy(name = Board.SHARED_NAME))
        link.boards.trySend(myBoard)
        link.boards.trySend(otherBoard) // its name arrived later
        assertEquals(listOf(otherBoard, myBoard), viewModel.state.value.foundBoards)

        viewModel.choose(myBoard)
        assertEquals(myBoard, link.connectedTo)
        link.events.trySend(LinkEvent.CodeNeeded(wrongCode = false))
        assertEquals(CodeStep.NEEDED, viewModel.state.value.codeStep)
        assertEquals(null, store.board) // the board has not accepted this phone yet
        viewModel.sendCode(1111)
        viewModel.sendCode(1111) // a second press waits for the answer
        assertEquals(CodeStep.CHECKING, viewModel.state.value.codeStep)
        link.events.trySend(LinkEvent.CodeNeeded(wrongCode = true))
        assertEquals(CodeStep.WRONG, viewModel.state.value.codeStep)
        viewModel.sendCode(1234)
        assertEquals(listOf(1111, 1234), link.codes)
        link.events.trySend(LinkEvent.Linked(myBoard.name))
        assertEquals(null, viewModel.state.value.codeStep)
        assertEquals(myBoard, store.board)

        viewModel.disconnect()
        viewModel.connect()
        assertEquals(1, link.searches)
        assertEquals(myBoard, link.connectedTo)
    }

    @Test
    fun keepsTheRememberedBoardWhenAnotherOneFails() {
        viewModel.search()
        link.boards.trySend(otherBoard)
        viewModel.choose(otherBoard)
        link.events.close(LinkException(LinkError.FAILED))
        assertEquals(MonitorState(error = LinkError.FAILED, board = myBoard), viewModel.state.value)
        assertEquals(myBoard, store.board)
    }

    @Test
    fun remembersTheNewNameAndReportsFailures() {
        viewModel.connect()
        link.events.trySend(LinkEvent.Linked(myBoard.name))
        link.events.trySend(LinkEvent.Reading(reading))
        val renamed = myBoard.copy(name = "Mi sensor")
        viewModel.rename("Mi sensor")
        assertEquals(renamed, viewModel.state.value.board)
        assertEquals(renamed, store.board)

        link.renameError = LinkException(LinkError.FAILED)
        viewModel.rename("Otro")
        assertTrue(viewModel.state.value.renameFailed)
        assertEquals(renamed, store.board)
    }

    @Test
    fun hidesTheOldValuesIfTheBoardForgotThisPhone() {
        viewModel.connect()
        link.events.trySend(LinkEvent.Reading(reading))
        link.events.trySend(LinkEvent.CodeNeeded(wrongCode = false))
        assertEquals(null, viewModel.state.value.reading)
    }

    @Test
    fun waitsForTheAnswerOfTheBoardToRecordANight() {
        val night = Night(1_767_092_400, 2560, 2612, 2541, AlertLevel.INFO, fromApp = true)
        viewModel.connect()
        link.events.trySend(LinkEvent.Reading(reading))
        link.events.trySend(LinkEvent.History(emptyList()))
        viewModel.recordNight()
        viewModel.recordNight() // a second press waits for the answer
        assertEquals(1, link.recordedNights)
        assertEquals(NightRequest.SENDING, viewModel.state.value.nightRequest)
        link.events.trySend(LinkEvent.History(listOf(night)))
        assertEquals(null, viewModel.state.value.nightRequest)
        assertEquals(listOf(night), viewModel.state.value.nights)

        viewModel.deleteNight(night)
        assertEquals(listOf(0), link.deletedNights)
        link.events.trySend(LinkEvent.NightRejected)
        link.events.trySend(LinkEvent.History(listOf(night))) // the board repeats the history
        assertEquals(NightRequest.EDIT_FAILED, viewModel.state.value.nightRequest)
        link.events.trySend(LinkEvent.History(emptyList())) // changed with the button
        assertEquals(null, viewModel.state.value.nightRequest)
        viewModel.deleteNight(night) // it is not there any more
        assertEquals(listOf(0), link.deletedNights)
    }

    @Test
    fun saysThatTheNightFailedWithoutAnAnswerOrAConnection() {
        viewModel.connect()
        link.events.trySend(LinkEvent.Reading(reading))
        viewModel.recordNight()
        scheduler.advanceTimeBy(11_000)
        assertEquals(NightRequest.FAILED, viewModel.state.value.nightRequest)

        link.nightError = LinkException(LinkError.FAILED)
        viewModel.recordNight()
        assertEquals(1, link.recordedNights)
        assertEquals(NightRequest.FAILED, viewModel.state.value.nightRequest)
        viewModel.disconnect()
        assertEquals(MonitorState(board = myBoard), viewModel.state.value)
    }

    @Test
    fun recognizesABoardByItsIdOrByItsOwnName() {
        assertTrue(myBoard.isSameAs(myBoard.copy(name = Board.SHARED_NAME)))
        assertTrue(myBoard.isSameAs(myBoard.copy(id = "new")))
        assertFalse(myBoard.isSameAs(otherBoard))
        assertFalse(Board("a", Board.SHARED_NAME).isSameAs(Board("b", Board.SHARED_NAME)))
    }
}
