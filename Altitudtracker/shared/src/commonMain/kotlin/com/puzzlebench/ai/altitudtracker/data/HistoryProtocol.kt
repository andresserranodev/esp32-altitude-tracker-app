package com.puzzlebench.ai.altitudtracker.data

/** A night recorded on the ESP32, and the day that ended with it. Altitudes are in metres. */
data class Night(
    /** When it was recorded, in seconds since 1970. Null if the board did not know the time. */
    val recordedAt: Long?,
    val sleepAltitude: Int,
    val maxAltitude: Int,
    /** Where the user slept the night before. Null for the first night. */
    val originAltitude: Int?,
    /** Level of that day, calculated by the ESP32. */
    val level: AlertLevel,
    val fromApp: Boolean,
) {
    /** The board does not accept another night from the app until this one is not recent. */
    fun isRecent(now: Long): Boolean = recordedAt != null && now - recordedAt in -GAP_SECONDS + 1..<GAP_SECONDS

    companion object {
        /** NIGHT_GAP_S in esp32-T-P/night_history.h. */
        const val GAP_SECONDS = 12L * 60 * 60
    }
}

/** Messages about the recorded nights, described in esp32-T-P/night_history.h. */
object HistoryProtocol {
    /** Every request carries the time, in seconds since 1970, because the board has no clock. */
    fun sync(time: Long): ByteArray = request(1, time)

    fun record(time: Long): ByteArray = request(2, time)

    fun delete(time: Long, position: Int, night: Night): ByteArray = request(3, time) + identity(position, night)

    fun changeDate(time: Long, position: Int, night: Night, recordedAt: Long, anyOrder: Boolean): ByteArray =
        request(if (anyOrder) 5 else 4, time) + identity(position, night) + littleEndian(recordedAt, 4)

    /** The altitude and the date avoid changing another night if a new one was just recorded. */
    private fun identity(position: Int, night: Night) = byteArrayOf(position.toByte()) +
        littleEndian(night.sleepAltitude.toLong(), 2) + littleEndian(night.recordedAt ?: 0, 4)

    private fun request(type: Byte, time: Long) = byteArrayOf(type) + littleEndian(time, 4)

    private fun littleEndian(value: Long, size: Int) = ByteArray(size) { (value shr (8 * it)).toByte() }
}

/** Joins the nights, which arrive one by one, the newest first. */
class HistoryReceiver {
    sealed interface Result {
        /** More nights are on their way. */
        data object Waiting : Result
        data class Complete(val nights: List<Night>) : Result

        /** A night did not arrive. */
        data object Incomplete : Result

        /** The board did not record, delete or date the night. */
        data object Rejected : Result

        /** The message comes from an incompatible version. */
        data object Unknown : Result
    }

    private val nights = mutableListOf<Night>()

    fun receive(bytes: ByteArray): Result = when (bytes.firstOrNull()?.toInt()) {
        1 -> if (bytes.size < NIGHT_SIZE) Result.Unknown else receiveNight(bytes)
        2 -> Result.Complete(emptyList())
        3 -> Result.Rejected
        else -> Result.Unknown
    }

    private fun receiveNight(bytes: ByteArray): Result {
        val count = bytes.unsigned(1)
        val position = bytes.unsigned(2)
        val level = AlertLevel.entries.find { it.code == bytes.unsigned(4) } ?: return Result.Unknown
        if (position == 0) nights.clear()
        if (position != nights.size) {
            // Only the end reports it, so that the history is requested again just once.
            return if (position == count - 1) Result.Incomplete else Result.Waiting
        }
        fun has(flag: Int) = bytes.unsigned(3) and flag != 0
        nights += Night(
            recordedAt = bytes.uint32(11).takeIf { it != 0L },
            sleepAltitude = bytes.int16(5),
            maxAltitude = bytes.int16(7),
            originAltitude = if (has(FLAG_ORIGIN)) bytes.int16(9) else null,
            level = level,
            fromApp = has(FLAG_FROM_APP),
        )
        return if (nights.size == count) Result.Complete(nights.toList()) else Result.Waiting
    }

    private companion object {
        const val NIGHT_SIZE = 15
        const val FLAG_ORIGIN = 1 shl 0
        const val FLAG_FROM_APP = 1 shl 1
    }
}
