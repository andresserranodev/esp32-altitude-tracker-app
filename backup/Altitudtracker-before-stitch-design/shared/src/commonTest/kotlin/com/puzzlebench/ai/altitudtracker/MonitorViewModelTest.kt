package com.puzzlebench.ai.altitudtracker

import com.puzzlebench.ai.altitudtracker.data.AltitudeLink
import com.puzzlebench.ai.altitudtracker.data.LinkError
import com.puzzlebench.ai.altitudtracker.data.LinkEvent
import com.puzzlebench.ai.altitudtracker.data.LinkException
import com.puzzlebench.ai.altitudtracker.data.SensorPacket
import com.puzzlebench.ai.altitudtracker.ui.ConnectionStatus
import com.puzzlebench.ai.altitudtracker.ui.MonitorState
import com.puzzlebench.ai.altitudtracker.ui.MonitorViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.consumeAsFlow
import kotlinx.coroutines.flow.onCompletion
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

    private class FakeLink : AltitudeLink {
        var events = Channel<LinkEvent>(Channel.UNLIMITED)
        var connections = 0
        var closed = 0
        val simulated = mutableListOf<Int>()
        var simulationError: LinkException? = null

        override fun connect(): Flow<LinkEvent> {
            connections++
            events = Channel(Channel.UNLIMITED)
            return events.consumeAsFlow().onCompletion { closed++ }
        }

        override suspend fun simulate(case: Int) {
            simulationError?.let { throw it }
            simulated += case
        }
    }

    private val reading = SensorPacket.decode(ByteArray(20).also { it[0] = 1 })!!
    private val link = FakeLink()
    private val time = TestTimeSource()
    private val viewModel by lazy { MonitorViewModel(link, time) }

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun keepsTheLastReadingWhileReconnecting() {
        viewModel.connect()
        assertEquals(ConnectionStatus.SEARCHING, viewModel.state.value.status)
        link.events.trySend(LinkEvent.Connecting)
        link.events.trySend(LinkEvent.Connected)
        link.events.trySend(LinkEvent.Reading(reading))
        assertEquals(MonitorState(ConnectionStatus.CONNECTED, reading), viewModel.state.value)
        link.events.trySend(LinkEvent.Reconnecting)
        assertEquals(MonitorState(ConnectionStatus.RECONNECTING, reading), viewModel.state.value)
    }

    @Test
    fun showsTheErrorAndCanTryAgain() {
        viewModel.connect()
        link.events.close(LinkException(LinkError.NOT_FOUND))
        assertEquals(MonitorState(error = LinkError.NOT_FOUND), viewModel.state.value)
        viewModel.connect()
        assertEquals(MonitorState(ConnectionStatus.SEARCHING), viewModel.state.value)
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
            MonitorState(ConnectionStatus.CONNECTED, reading, simulationFailed = true),
            viewModel.state.value,
        )
        link.simulationError = null
        viewModel.simulate(2)
        assertEquals(MonitorState(ConnectionStatus.CONNECTED, reading), viewModel.state.value)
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
        assertEquals(MonitorState(), viewModel.state.value)
    }
}
