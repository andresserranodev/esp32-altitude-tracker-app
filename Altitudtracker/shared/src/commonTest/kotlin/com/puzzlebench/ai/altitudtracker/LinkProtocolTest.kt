package com.puzzlebench.ai.altitudtracker

import com.puzzlebench.ai.altitudtracker.data.LinkAnswer
import com.puzzlebench.ai.altitudtracker.data.LinkProtocol
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** tests/altitude_alert_test.cpp checks the same bytes on the side of the ESP32. */
class LinkProtocolTest {
    @Test
    fun encodesTheMessagesOfTheEsp32() {
        assertContentEquals(byteArrayOf(1) + ByteArray(16) { 7 }, LinkProtocol.hello(ByteArray(16) { 7 }))
        assertContentEquals(byteArrayOf(0x02, 0xD2.toByte(), 0x04, 0x00, 0x00), LinkProtocol.code(1234))
        assertContentEquals(byteArrayOf(3, 'A'.code.toByte(), 'b'.code.toByte()), LinkProtocol.rename("Ab"))
    }

    @Test
    fun decodesTheAnswerWithTheName() {
        val name = "Altitud Tracker-F2A"
        assertEquals(
            LinkAnswer(LinkAnswer.Status.READY, name),
            LinkProtocol.decodeAnswer(byteArrayOf(2) + name.encodeToByteArray()),
        )
        assertEquals(LinkAnswer.Status.CODE_NEEDED, LinkProtocol.decodeAnswer(byteArrayOf(1))?.status)
        assertEquals(LinkAnswer.Status.WRONG_CODE, LinkProtocol.decodeAnswer(byteArrayOf(3))?.status)
        assertNull(LinkProtocol.decodeAnswer(byteArrayOf()))
        assertNull(LinkProtocol.decodeAnswer(byteArrayOf(9)))
    }

    @Test
    fun limitsTheNameByItsBytes() {
        assertTrue(LinkProtocol.nameFits("1234567890123456789"))
        assertFalse(LinkProtocol.nameFits("12345678901234567890"))
        assertFalse(LinkProtocol.nameFits("123456789012345678ñ"))
        assertFalse(LinkProtocol.nameFits("two\nlines"))
    }
}
