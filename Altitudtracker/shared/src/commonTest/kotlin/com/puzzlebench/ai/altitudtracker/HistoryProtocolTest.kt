package com.puzzlebench.ai.altitudtracker

import com.puzzlebench.ai.altitudtracker.data.AlertLevel
import com.puzzlebench.ai.altitudtracker.data.HistoryProtocol
import com.puzzlebench.ai.altitudtracker.data.HistoryReceiver
import com.puzzlebench.ai.altitudtracker.data.HistoryReceiver.Result
import com.puzzlebench.ai.altitudtracker.data.Night
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val NOW = 1_767_092_400L

/** tests/altitude_alert_test.cpp checks the same bytes on the side of the ESP32. */
class HistoryProtocolTest {
    private val receiver = HistoryReceiver()
    private val night = Night(
        recordedAt = NOW,
        sleepAltitude = 2560,
        maxAltitude = 2612,
        originAltitude = 2541,
        level = AlertLevel.INFO,
        fromApp = false,
    )

    private fun message(count: Int = 1, position: Int = 0, flags: Int = 1, level: Int = 2) = byteArrayOf(
        0x01, count.toByte(), position.toByte(), flags.toByte(), level.toByte(), 0x00, 0x0A, 0x34, 0x0A,
        0xED.toByte(), 0x09, 0xB0.toByte(), 0xB0.toByte(), 0x53, 0x69,
    )

    @Test
    fun encodesTheRequestsWithTheTime() {
        val time = byteArrayOf(0xB0.toByte(), 0xB0.toByte(), 0x53, 0x69)
        assertContentEquals(byteArrayOf(1) + time, HistoryProtocol.sync(NOW))
        assertContentEquals(byteArrayOf(2) + time, HistoryProtocol.record(NOW))
        assertContentEquals(
            byteArrayOf(3) + time + byteArrayOf(1, 0x00, 0x0A) + time,
            HistoryProtocol.delete(NOW, position = 1, night),
        )
    }

    @Test
    fun encodesTheNewDateOfANight() {
        assertContentEquals(
            byteArrayOf(
                0x04, 0xB0.toByte(), 0xB0.toByte(), 0x53, 0x69, 0x00, 0x00,
                0x0A, 0x00, 0x00, 0x00, 0x00, 0x00, 0x5F, 0x52, 0x69,
            ),
            HistoryProtocol.changeDate(NOW, 0, night.copy(recordedAt = null), 1_767_005_952, anyOrder = false),
        )
        assertEquals(5, HistoryProtocol.changeDate(NOW, 0, night, NOW, anyOrder = true).first())
    }

    @Test
    fun decodesANight() {
        assertEquals(Result.Complete(listOf(night)), receiver.receive(message()))
        val first = night.copy(recordedAt = null, originAltitude = null, fromApp = true)
        val undated = message(flags = 2).also { it.fill(0, 11, 15) }
        assertEquals(Result.Complete(listOf(first)), receiver.receive(undated))
    }

    @Test
    fun joinsTheNightsAndNoticesTheMissingOnes() {
        assertEquals(Result.Waiting, receiver.receive(message(count = 3, position = 0)))
        assertEquals(Result.Waiting, receiver.receive(message(count = 3, position = 1)))
        assertEquals(Result.Complete(listOf(night, night, night)), receiver.receive(message(count = 3, position = 2)))

        assertEquals(Result.Waiting, receiver.receive(message(count = 3, position = 0)))
        assertEquals(Result.Incomplete, receiver.receive(message(count = 3, position = 2)))
        assertEquals(Result.Complete(emptyList()), receiver.receive(byteArrayOf(2)))
    }

    @Test
    fun recognizesTheOtherAnswers() {
        assertEquals(Result.Rejected, receiver.receive(byteArrayOf(3)))
        assertEquals(Result.Unknown, receiver.receive(byteArrayOf()))
        assertEquals(Result.Unknown, receiver.receive(byteArrayOf(9)))
        assertEquals(Result.Unknown, receiver.receive(message().copyOf(10)))
        assertEquals(Result.Unknown, receiver.receive(message(level = 7)))
    }

    @Test
    fun aNightIsRecentForTwelveHours() {
        assertTrue(night.isRecent(NOW) && night.isRecent(NOW + Night.GAP_SECONDS - 1))
        assertFalse(night.isRecent(NOW + Night.GAP_SECONDS))
        assertTrue(night.isRecent(NOW - 60)) // the clock of another phone was ahead
        assertFalse(night.copy(recordedAt = null).isRecent(NOW))
    }
}
