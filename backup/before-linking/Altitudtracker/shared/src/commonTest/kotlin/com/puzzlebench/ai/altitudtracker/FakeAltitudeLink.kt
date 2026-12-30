package com.puzzlebench.ai.altitudtracker

import com.puzzlebench.ai.altitudtracker.data.AltitudeLink
import com.puzzlebench.ai.altitudtracker.data.Board
import com.puzzlebench.ai.altitudtracker.data.LinkEvent
import com.puzzlebench.ai.altitudtracker.data.LinkException
import com.puzzlebench.ai.altitudtracker.ui.BoardStore
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.consumeAsFlow
import kotlinx.coroutines.flow.onCompletion

/** Plays the part of the ESP32: the test sends the events that Bluetooth would send. */
class FakeAltitudeLink : AltitudeLink {
    var events = Channel<LinkEvent>(Channel.UNLIMITED)
    var boards = Channel<Board>(Channel.UNLIMITED)
    var searches = 0
    var connections = 0
    var connectedTo: Board? = null
    var closed = 0
    val simulated = mutableListOf<Int>()
    var simulationError: LinkException? = null

    override fun search(): Flow<Board> {
        searches++
        boards = Channel(Channel.UNLIMITED)
        return boards.consumeAsFlow()
    }

    override fun connect(board: Board): Flow<LinkEvent> {
        connections++
        connectedTo = board
        events = Channel(Channel.UNLIMITED)
        return events.consumeAsFlow().onCompletion { closed++ }
    }

    override suspend fun simulate(case: Int) {
        simulationError?.let { throw it }
        simulated += case
    }
}

class FakeBoardStore(override var board: Board? = null) : BoardStore

val myBoard = Board("id-1", "AltitudTracker-3F2A")
val otherBoard = Board("id-2", "AltitudTracker-91C4")
