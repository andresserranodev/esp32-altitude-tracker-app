package com.puzzlebench.ai.altitudtracker.data

import com.juul.kable.Advertisement
import com.juul.kable.Peripheral
import com.juul.kable.Scanner
import com.juul.kable.State
import com.juul.kable.UnmetRequirementException
import com.juul.kable.UnmetRequirementReason
import com.juul.kable.WriteType
import com.juul.kable.characteristicOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.channels.ProducerScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.seconds
import kotlin.uuid.Uuid

/**
 * Bluetooth Low Energy connection. The identifiers match esp32-T-P/ble_server.h. The boards recognize
 * this phone by [phoneKey].
 */
class BluetoothAltitudeLink(private val phoneKey: ByteArray) : AltitudeLink {
    private var current: Peripheral? = null

    override fun search(): Flow<Board> = channelFlow {
        val found = mutableMapOf<String, Board>()
        val timeout = launch {
            delay(SEARCH_TIMEOUT)
            throw LinkException(LinkError.NOT_FOUND)
        }
        advertisements().collect { advertisement ->
            timeout.cancel()
            val id = advertisement.identifier.toString()
            // The name can arrive after the board itself.
            val board = Board(id, advertisement.boardName() ?: found[id]?.name ?: Board.SHARED_NAME)
            if (found.put(id, board) != board) send(board)
        }
    }.catch { throw it.toLinkException() }

    override fun connect(board: Board): Flow<LinkEvent> = channelFlow {
        send(LinkEvent.Searching)
        val advertisement = withTimeoutOrNull(SEARCH_TIMEOUT) {
            advertisements().first {
                Board(it.identifier.toString(), it.boardName() ?: Board.SHARED_NAME).isSameAs(board)
            }
        } ?: throw LinkException(LinkError.NOT_FOUND)

        send(LinkEvent.Connecting)
        val peripheral = Peripheral(advertisement)
        current = peripheral
        try {
            stayConnected(peripheral)
        } finally {
            if (current === peripheral) current = null
            withContext(NonCancellable) {
                withTimeoutOrNull(DISCONNECT_TIMEOUT) { peripheral.disconnect() }
                peripheral.close()
            }
        }
    }.catch { throw it.toLinkException() }

    override suspend fun sendCode(code: Int) = write(LINK, LinkProtocol.code(code))

    override suspend fun rename(name: String) = write(LINK, LinkProtocol.rename(name))

    override suspend fun simulate(case: Int) = write(SIMULATION, byteArrayOf(case.toByte()))

    private suspend fun write(characteristic: Uuid, message: ByteArray) {
        try {
            val peripheral = current ?: throw LinkException(LinkError.FAILED)
            withTimeout(WRITE_TIMEOUT) {
                peripheral.write(
                    characteristicOf(SERVICE, characteristic),
                    message,
                    WriteType.WithResponse,
                )
            }
        } catch (e: TimeoutCancellationException) {
            throw LinkException(LinkError.FAILED, e)
        } catch (e: Exception) {
            throw e.toLinkException()
        }
    }

    private fun advertisements() = Scanner { filters { match { services = listOf(SERVICE) } } }.advertisements

    private fun Advertisement.boardName(): String? = name?.takeIf { it.isNotBlank() }

    private suspend fun ProducerScope<LinkEvent>.stayConnected(peripheral: Peripheral) {
        var codePending = false
        val link = characteristicOf(SERVICE, LINK)
        // The observations survive reconnections, so they are started only once.
        launch {
            // On every connection, the phone says who it is once it can hear the answer.
            peripheral.observe(link) {
                peripheral.write(link, LinkProtocol.hello(phoneKey), WriteType.WithResponse)
            }.collect { bytes ->
                val answer = LinkProtocol.decodeAnswer(bytes) ?: throw LinkException(LinkError.INCOMPATIBLE)
                codePending = answer.status != LinkAnswer.Status.READY
                send(
                    if (codePending) LinkEvent.CodeNeeded(answer.status == LinkAnswer.Status.WRONG_CODE)
                    else LinkEvent.Linked(answer.boardName),
                )
            }
        }
        launch {
            peripheral.observe(characteristicOf(SERVICE, READING)).collect { bytes ->
                val reading = SensorPacket.decode(bytes) ?: throw LinkException(LinkError.INCOMPATIBLE)
                send(LinkEvent.Reading(reading))
            }
        }

        var wasConnected = false
        while (true) {
            try {
                peripheral.connect()
                wasConnected = true
                send(LinkEvent.Connected)
                peripheral.state.first { it is State.Disconnected }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!wasConnected) throw e
            }
            // The board closes the connection if the code takes too long.
            if (codePending) throw LinkException(LinkError.NOT_LINKED)
            send(LinkEvent.Reconnecting)
            delay(RETRY_DELAY)
        }
    }

    private fun Throwable.toLinkException(): Throwable = when (this) {
        is CancellationException, is LinkException -> this
        is UnmetRequirementException -> LinkException(
            when (reason) {
                UnmetRequirementReason.BluetoothDisabled -> LinkError.BLUETOOTH_OFF
                UnmetRequirementReason.LocationServicesDisabled -> LinkError.LOCATION_OFF
            },
            this,
        )
        else -> {
            // A board with an old program does not have every characteristic.
            val oldProgram = generateSequence(this) { it.cause }.any { it is NoSuchElementException }
            LinkException(if (oldProgram) LinkError.INCOMPATIBLE else LinkError.FAILED, this)
        }
    }

    private companion object {
        val SERVICE = Uuid.parse("7a1e0001-8d2c-4b6f-9a35-1f0c5e2d7b90")
        val READING = Uuid.parse("7a1e0002-8d2c-4b6f-9a35-1f0c5e2d7b90")
        val SIMULATION = Uuid.parse("7a1e0003-8d2c-4b6f-9a35-1f0c5e2d7b90")
        val LINK = Uuid.parse("7a1e0004-8d2c-4b6f-9a35-1f0c5e2d7b90")
        val SEARCH_TIMEOUT = 15.seconds
        val DISCONNECT_TIMEOUT = 5.seconds
        val WRITE_TIMEOUT = 5.seconds
        val RETRY_DELAY = 3.seconds
    }
}
