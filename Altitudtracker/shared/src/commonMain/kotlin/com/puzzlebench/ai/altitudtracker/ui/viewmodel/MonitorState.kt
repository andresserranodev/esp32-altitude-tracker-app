package com.puzzlebench.ai.altitudtracker.ui.viewmodel

import com.puzzlebench.ai.altitudtracker.data.Board
import com.puzzlebench.ai.altitudtracker.data.LinkError
import com.puzzlebench.ai.altitudtracker.data.Night
import com.puzzlebench.ai.altitudtracker.data.SensorReading

enum class ConnectionStatus { DISCONNECTED, SEARCHING, CONNECTING, CONNECTED, RECONNECTING }

/** What happens with the code that links this phone with a new board. */
enum class CodeStep { NEEDED, CHECKING, WRONG }

/** What happens with the last request to record, delete or date a night. */
enum class NightRequest { SENDING, FAILED, EDIT_FAILED }

data class MonitorState(
    val status: ConnectionStatus = ConnectionStatus.DISCONNECTED,
    val reading: SensorReading? = null,
    val error: LinkError? = null,
    /** The ESP32 did not accept the last simulation request. */
    val simulationFailed: Boolean = false,
    /** The board in use, or the one that Connect will look for. Null if none was chosen yet. */
    val board: Board? = null,
    /** Boards found while choosing one. */
    val foundBoards: List<Board> = emptyList(),
    /** Null when the board does not ask for the code. */
    val codeStep: CodeStep? = null,
    val renameFailed: Boolean = false,
    /** Nights that the board remembers, the newest first. Null until they arrive. */
    val nights: List<Night>? = null,
    /** Null when there is nothing to wait for or to explain. */
    val nightRequest: NightRequest? = null,
)
