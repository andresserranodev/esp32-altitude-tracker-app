package com.puzzlebench.ai.altitudtracker.data

/** Answer of the ESP32 to every linking message. */
data class LinkAnswer(val status: Status, val boardName: String) {
    enum class Status { CODE_NEEDED, READY, WRONG_CODE }
}

/** Messages that link this phone with a board and rename it, described in esp32-T-P/phone_link.h. */
object LinkProtocol {
    const val CODE_LENGTH = 4
    private const val MAX_NAME_BYTES = 19

    /** Goes first in every connection. [phoneKey] has 16 bytes. */
    fun hello(phoneKey: ByteArray): ByteArray = byteArrayOf(1) + phoneKey

    fun code(code: Int): ByteArray = byteArrayOf(2) + ByteArray(4) { (code shr (8 * it)).toByte() }

    fun rename(name: String): ByteArray = byteArrayOf(3) + name.encodeToByteArray()

    /** Accented letters use two bytes, so they fill the name sooner. */
    fun nameFits(name: String): Boolean =
        name.encodeToByteArray().size <= MAX_NAME_BYTES && name.none { it.isISOControl() }

    fun decodeAnswer(bytes: ByteArray): LinkAnswer? {
        val status = when (bytes.firstOrNull()?.toInt()) {
            1 -> LinkAnswer.Status.CODE_NEEDED
            2 -> LinkAnswer.Status.READY
            3 -> LinkAnswer.Status.WRONG_CODE
            else -> return null
        }
        return LinkAnswer(status, bytes.decodeToString(startIndex = 1))
    }
}
