package com.puzzlebench.ai.altitudtracker.data

/** Risk level calculated by the ESP32. */
enum class AlertLevel(val code: Int) {
    OK(1), INFO(2), CAUTION(3), HIGH_RISK(4), CRITICAL(5),
}

/** Extra advice for a trip from sea level in one day. */
enum class SeaLevelAdvice { NONE, MODERATE, MODERATE_HIGH }

/** One message of the ESP32. Altitudes are in metres. */
data class SensorReading(
    val temperatureCelsius: Float?,
    val altitude: Int?,
    val pressureHpa: Float?,
    /** Null while there is no altitude. */
    val level: AlertLevel?,
    val suggestRestNight: Boolean,
    val advice: SeaLevelAdvice,
    /** Where the user slept last night. Null until a night is recorded. */
    val originAltitude: Int?,
    val maxAltitude: Int,
    val sleepAltitude: Int,
    val accumulatedAscent: Int,
    val nightsAbove2500: Int,
    val nightOverdue: Boolean,
    /** Number of the simulated case, or null for real readings. */
    val simulatedCase: Int?,
)

/** Decodes the Bluetooth message. The format is described in esp32-T-P/ble_packet.h. */
object SensorPacket {
    private const val VERSION = 1
    private const val SIZE = 20

    private const val FLAG_TEMPERATURE = 1 shl 0
    private const val FLAG_ALTITUDE = 1 shl 1
    private const val FLAG_ORIGIN = 1 shl 2
    private const val FLAG_REST_NIGHT = 1 shl 3
    private const val FLAG_NIGHT_OVERDUE = 1 shl 4

    /** Returns null if the message comes from an incompatible version. */
    fun decode(bytes: ByteArray): SensorReading? {
        if (bytes.size < SIZE || bytes.unsigned(0) != VERSION) return null
        fun has(flag: Int) = bytes.unsigned(1) and flag != 0

        val hasAltitude = has(FLAG_ALTITUDE)
        val level = AlertLevel.entries.find { it.code == bytes.unsigned(2) }
        if (hasAltitude && level == null) return null

        return SensorReading(
            temperatureCelsius = if (has(FLAG_TEMPERATURE)) bytes.int16(4) / 10f else null,
            altitude = if (hasAltitude) bytes.int16(6) else null,
            pressureHpa = if (hasAltitude) (bytes.int16(16) and 0xFFFF) / 10f else null,
            level = if (hasAltitude) level else null,
            suggestRestNight = has(FLAG_REST_NIGHT),
            advice = SeaLevelAdvice.entries.getOrElse(bytes.unsigned(3)) { SeaLevelAdvice.NONE },
            originAltitude = if (has(FLAG_ORIGIN)) bytes.int16(8) else null,
            maxAltitude = bytes.int16(10),
            sleepAltitude = bytes.int16(12),
            accumulatedAscent = bytes.int16(14),
            nightsAbove2500 = bytes.unsigned(18),
            nightOverdue = has(FLAG_NIGHT_OVERDUE),
            simulatedCase = bytes.unsigned(19).takeIf { it > 0 },
        )
    }

    private fun ByteArray.unsigned(index: Int): Int = this[index].toInt() and 0xFF

    private fun ByteArray.int16(index: Int): Int =
        (unsigned(index) or (unsigned(index + 1) shl 8)).toShort().toInt()
}
