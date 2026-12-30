package com.puzzlebench.ai.altitudtracker

import com.puzzlebench.ai.altitudtracker.data.AlertLevel
import com.puzzlebench.ai.altitudtracker.data.SeaLevelAdvice
import com.puzzlebench.ai.altitudtracker.data.SensorPacket
import com.puzzlebench.ai.altitudtracker.data.SensorReading
import com.puzzlebench.ai.altitudtracker.ui.components.oneDecimal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class SensorPacketTest {

    /** The same bytes that tests/altitude_alert_test.cpp expects from the ESP32. */
    private val packet = intArrayOf(
        0x01, 0x0F, 0x04, 0x00, 0x97, 0xFF, 0x24, 0x13, 0xF0, 0x0A,
        0x24, 0x13, 0x24, 0x13, 0x6C, 0x07, 0xA7, 0x15, 0x01, 0x09,
    ).map { it.toByte() }.toByteArray()

    @Test
    fun decodesTheMessageOfTheEsp32() {
        assertEquals(
            SensorReading(
                temperatureCelsius = -10.5f,
                altitude = 4900,
                pressureHpa = 554.3f,
                level = AlertLevel.HIGH_RISK,
                suggestRestNight = true,
                advice = SeaLevelAdvice.NONE,
                originAltitude = 2800,
                maxAltitude = 4900,
                sleepAltitude = 4900,
                accumulatedAscent = 1900,
                nightsAbove2500 = 1,
                nightOverdue = false,
                simulatedCase = 9,
            ),
            SensorPacket.decode(packet),
        )
    }

    @Test
    fun missingValuesAreNull() {
        val reading = assertNotNull(SensorPacket.decode(ByteArray(20).also { it[0] = 1 }))
        assertNull(reading.temperatureCelsius)
        assertNull(reading.altitude)
        assertNull(reading.pressureHpa)
        assertNull(reading.level)
        assertNull(reading.originAltitude)
        assertNull(reading.simulatedCase)
    }

    @Test
    fun rejectsIncompatibleMessages() {
        assertNull(SensorPacket.decode(ByteArray(0)))
        assertNull(SensorPacket.decode(packet.copyOf(19)))
        assertNull(SensorPacket.decode(packet.copyOf().also { it[0] = 2 }))
        assertNull(SensorPacket.decode(packet.copyOf().also { it[2] = 6 }))
    }

    @Test
    fun formatsOneDecimal() {
        assertEquals("24.9", 24.9f.oneDecimal())
        assertEquals("-0.5", (-0.5f).oneDecimal())
        assertEquals("0.0", (-0.04f).oneDecimal())
        assertEquals("752.0", 752f.oneDecimal())
    }
}
