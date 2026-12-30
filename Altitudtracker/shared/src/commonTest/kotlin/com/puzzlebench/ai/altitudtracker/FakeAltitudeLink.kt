package com.puzzlebench.ai.altitudtracker

import com.puzzlebench.ai.altitudtracker.data.AltitudeLink
import com.puzzlebench.ai.altitudtracker.data.Board
import com.puzzlebench.ai.altitudtracker.data.BoardStore
import com.puzzlebench.ai.altitudtracker.data.LinkEvent
import com.puzzlebench.ai.altitudtracker.data.LinkException
import com.puzzlebench.ai.altitudtracker.data.Night
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.consumeAsFlow
import kotlinx.coroutines.flow.onCompletion
import kotlin.uuid.Uuid

/** Plays the part of the ESP32: the test sends the events that Bluetooth would send. */
class FakeAltitudeLink : AltitudeLink {
    var events = Channel<LinkEvent>(Channel.UNLIMITED)
    var boards = Channel<Board>(Channel.UNLIMITED)
    var searches = 0
    var connections = 0
    var connectedTo: Board? = null
    var closed = 0
    val simulated = mutableListOf<Int>()
    val codes = mutableListOf<Int>()
    var renameError: LinkException? = null
    var simulationError: LinkException? = null
    var recordedNights = 0

    /** Positions of the deleted nights. */
    val deletedNights = mutableListOf<Int>()

    /** Position of each night and its new time. */
    val newDates = mutableListOf<Pair<Int, Long>>()
    var datesInAnyOrder = false
    var nightError: LinkException? = null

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

    override suspend fun sendCode(code: Int) {
        codes += code
    }

    /** Answers like the board: with its new name. */
    override suspend fun rename(name: String) {
        renameError?.let { throw it }
        events.send(LinkEvent.Linked(name))
    }

    override suspend fun simulate(case: Int) {
        simulationError?.let { throw it }
        simulated += case
    }

    override suspend fun recordNight() {
        nightError?.let { throw it }
        recordedNights++
    }

    override suspend fun deleteNight(position: Int, night: Night) {
        nightError?.let { throw it }
        deletedNights += position
    }

    override suspend fun changeNightDate(position: Int, night: Night, recordedAt: Long, anyOrder: Boolean) {
        nightError?.let { throw it }
        newDates += position to recordedAt
        datesInAnyOrder = anyOrder
    }
}

class FakeBoardStore(override var board: Board? = null) : BoardStore {
    override val phoneKey = Uuid.random()
}

val myBoard = Board("id-1", "AT-Buddy-F2A")
val otherBoard = Board("id-2", "AT-Buddy-1C4")
