package com.puzzlebench.ai.altitudtracker.data

import kotlinx.coroutines.flow.Flow

sealed interface LinkEvent {
    data object Searching : LinkEvent
    data object Connecting : LinkEvent
    data object Connected : LinkEvent
    data object Reconnecting : LinkEvent
    data class Reading(val reading: SensorReading) : LinkEvent
}

enum class LinkError { PERMISSION_DENIED, BLUETOOTH_OFF, LOCATION_OFF, NOT_FOUND, INCOMPATIBLE, FAILED }

class LinkException(val error: LinkError, cause: Throwable? = null) : Exception(error.name, cause)

/** Connection with the ESP32. */
interface AltitudeLink {
    /**
     * Emits the boards nearby as it finds them, and the same one again when its name changes. It
     * searches until the collection is cancelled. Fails with [LinkException] if there are none.
     */
    fun search(): Flow<Board>

    /**
     * Finds that board, connects and emits its readings. It reconnects by itself, always to the
     * same board, when the connection drops. Cancelling the collection disconnects. Fails with
     * [LinkException].
     */
    fun connect(board: Board): Flow<LinkEvent>

    /**
     * Asks the ESP32 to simulate a case, from 1. Zero, or a number after the last case, goes back
     * to the real readings. Fails with [LinkException].
     */
    suspend fun simulate(case: Int)
}
