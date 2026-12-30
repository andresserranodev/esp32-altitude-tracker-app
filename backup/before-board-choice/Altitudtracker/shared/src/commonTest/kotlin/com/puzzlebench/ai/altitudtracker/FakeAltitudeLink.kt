package com.puzzlebench.ai.altitudtracker

import com.puzzlebench.ai.altitudtracker.data.AltitudeLink
import com.puzzlebench.ai.altitudtracker.data.LinkEvent
import com.puzzlebench.ai.altitudtracker.data.LinkException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.consumeAsFlow
import kotlinx.coroutines.flow.onCompletion

/** Plays the part of the ESP32: the test sends the events that Bluetooth would send. */
class FakeAltitudeLink : AltitudeLink {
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
