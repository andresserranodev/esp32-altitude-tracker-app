package com.puzzlebench.ai.altitudtracker.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.puzzlebench.ai.altitudtracker.data.AltitudeLink
import com.puzzlebench.ai.altitudtracker.data.BluetoothAltitudeLink
import com.puzzlebench.ai.altitudtracker.data.Board
import com.puzzlebench.ai.altitudtracker.data.BoardStore
import com.puzzlebench.ai.altitudtracker.data.LinkError
import com.puzzlebench.ai.altitudtracker.data.LinkEvent
import com.puzzlebench.ai.altitudtracker.data.LinkException
import com.puzzlebench.ai.altitudtracker.data.Night
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

class MonitorViewModel(
    private val boardStore: BoardStore,
    private val link: AltitudeLink = BluetoothAltitudeLink(boardStore.phoneKey.toByteArray()),
    private val timeSource: TimeSource = TimeSource.Monotonic,
) : ViewModel() {
    private val _state = MutableStateFlow(MonitorState(board = boardStore.board))
    val state: StateFlow<MonitorState> = _state.asStateFlow()

    private val _debugEnabled = MutableStateFlow(false)

    /** Shows the simulation. It is off every time the app starts. */
    val debugEnabled: StateFlow<Boolean> = _debugEnabled.asStateFlow()

    private var versionTaps = 0
    private var debugEnabledAt: TimeMark? = null
    private var connection: Job? = null
    private var simulation: Job? = null
    private var naming: Job? = null
    private var nightChange: Job? = null
    private var nightFailure = NightRequest.FAILED

    /** Connects to the board of this phone. The first time, searches so that the person can choose it. */
    fun connect() {
        if (connection?.isActive == true) return
        boardStore.board?.let(::connectTo) ?: search()
    }

    /** Looks for every board nearby. The remembered one does not change until another one works. */
    fun search() {
        if (connection?.isActive == true) return
        start(MonitorState(status = ConnectionStatus.SEARCHING)) {
            link.search().collect { board ->
                _state.update { state ->
                    val known = state.foundBoards.any { it.id == board.id }
                    state.copy(
                        foundBoards = if (known) {
                            state.foundBoards.map { if (it.id == board.id) board else it }
                        } else {
                            state.foundBoards + board
                        },
                    )
                }
            }
        }
    }

    fun choose(board: Board) {
        connection?.cancel()
        connectTo(board)
    }

    private fun connectTo(board: Board) = start(MonitorState(status = ConnectionStatus.SEARCHING, board = board)) {
        link.connect(board).collect { event ->
            if (event is LinkEvent.Linked) boardStore.board = board.copy(name = event.boardName)
            onEvent(event)
        }
    }

    private fun start(initial: MonitorState, work: suspend () -> Unit) {
        _state.value = initial
        connection = viewModelScope.launch {
            try {
                work()
            } catch (e: LinkException) {
                _state.value = MonitorState(error = e.error, board = boardStore.board)
            }
        }
    }

    /** Sends the code that the display of the board shows. */
    fun sendCode(code: Int) {
        if (_state.value.codeStep.let { it == null || it == CodeStep.CHECKING }) return
        _state.update { it.copy(codeStep = CodeStep.CHECKING) }
        viewModelScope.launch {
            try {
                link.sendCode(code)
            } catch (_: LinkException) {
                _state.update { if (it.codeStep == null) it else it.copy(codeStep = CodeStep.NEEDED) }
            }
        }
    }

    /** Changes the name of the board for every phone. */
    fun rename(name: String) {
        if (naming?.isActive == true) return
        naming = viewModelScope.launch {
            _state.update { it.copy(renameFailed = false) }
            try {
                link.rename(name)
            } catch (_: LinkException) {
                _state.update { if (it.reading == null) it else it.copy(renameFailed = true) }
            }
        }
    }

    /** Records that the user slept at the current altitude. The board decides if it is possible. */
    fun recordNight() = changeNights(link::recordNight)

    /** Deletes a night, and the board calculates the alerts again. */
    fun deleteNight(night: Night) = editNight(night) { link.deleteNight(it, night) }

    /** Adds or corrects when a night was recorded, in seconds since 1970. The debug mode accepts any order. */
    fun changeNightDate(night: Night, recordedAt: Long) =
        editNight(night) { link.changeNightDate(it, night, recordedAt, anyOrder = debugEnabled.value) }

    private fun editNight(night: Night, request: suspend (position: Int) -> Unit) {
        val position = _state.value.nights.orEmpty().indexOf(night)
        if (position >= 0) changeNights({ request(position) }, NightRequest.EDIT_FAILED)
    }

    private fun changeNights(request: suspend () -> Unit, failure: NightRequest = NightRequest.FAILED) {
        if (_state.value.nightRequest == NightRequest.SENDING) return
        nightFailure = failure
        _state.update { it.copy(nightRequest = NightRequest.SENDING) }
        nightChange?.cancel()
        nightChange = viewModelScope.launch {
            try {
                request()
                delay(NIGHT_TIMEOUT) // the answer is an event of the board
            } catch (_: LinkException) {
            }
            _state.update {
                if (it.nightRequest == NightRequest.SENDING) it.copy(nightRequest = failure) else it
            }
        }
    }

    /** Shows a simulated case, from 1, or the real readings with 0. */
    fun simulate(case: Int) {
        if (simulation?.isActive == true) return
        simulation = viewModelScope.launch {
            _state.update { it.copy(simulationFailed = false) }
            try {
                link.simulate(case)
            } catch (e: LinkException) {
                _state.update { if (it.reading == null) it else it.copy(simulationFailed = true) }
            }
        }
    }

    /** Seven taps on the version turn the debug mode on. One more tap turns it off. */
    fun onVersionTap() {
        if (_debugEnabled.value) {
            // Whoever taps fast can go past seven: those extra taps must not turn it off again.
            if (debugEnabledAt?.let { it.elapsedNow() < EXTRA_TAPS_IGNORED } == true) return
            _debugEnabled.value = false
            if (_state.value.reading?.simulatedCase != null) simulate(0)
        } else if (++versionTaps == TAPS_TO_ENABLE_DEBUG) {
            versionTaps = 0
            debugEnabledAt = timeSource.markNow()
            _debugEnabled.value = true
        }
    }

    fun disconnect() {
        simulation?.cancel()
        naming?.cancel()
        nightChange?.cancel()
        connection?.cancel()
        connection = null
        _state.value = MonitorState(board = boardStore.board)
    }

    fun onPermissionDenied() {
        _state.value = MonitorState(error = LinkError.PERMISSION_DENIED, board = boardStore.board)
    }

    private fun onEvent(event: LinkEvent) = _state.update { state ->
        when (event) {
            LinkEvent.Searching -> state.copy(status = ConnectionStatus.SEARCHING)

            LinkEvent.Connecting -> state.copy(status = ConnectionStatus.CONNECTING)

            LinkEvent.Connected -> state.copy(status = ConnectionStatus.CONNECTED)

            // Without the permission of the board, the old values must not look like its own.
            is LinkEvent.CodeNeeded -> state.copy(
                status = ConnectionStatus.CONNECTED,
                reading = null,
                nights = null,
                nightRequest = null,
                codeStep = if (event.wrongCode) CodeStep.WRONG else CodeStep.NEEDED,
            )

            is LinkEvent.Linked -> state.copy(
                status = ConnectionStatus.CONNECTED,
                board = state.board?.copy(name = event.boardName),
                codeStep = null,
            )

            LinkEvent.Reconnecting -> state.copy(status = ConnectionStatus.RECONNECTING)

            is LinkEvent.Reading -> state.copy(status = ConnectionStatus.CONNECTED, reading = event.reading)

            is LinkEvent.History -> state.copy(
                nights = event.nights,
                // After a rejection the same history comes again, and the explanation must stay.
                nightRequest = state.nightRequest.takeIf { it != NightRequest.SENDING && event.nights == state.nights },
            )

            LinkEvent.NightRejected -> state.copy(nightRequest = nightFailure)
        }
    }

    private companion object {
        const val TAPS_TO_ENABLE_DEBUG = 7
        val NIGHT_TIMEOUT = 10.seconds
        val EXTRA_TAPS_IGNORED = 1.seconds
    }
}
