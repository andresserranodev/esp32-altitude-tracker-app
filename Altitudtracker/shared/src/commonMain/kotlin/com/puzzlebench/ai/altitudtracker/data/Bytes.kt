package com.puzzlebench.ai.altitudtracker.data

// Numbers of the messages of the ESP32, which are little-endian.

internal fun ByteArray.unsigned(index: Int): Int = this[index].toInt() and 0xFF

internal fun ByteArray.int16(index: Int): Int = (unsigned(index) or (unsigned(index + 1) shl 8)).toShort().toInt()

internal fun ByteArray.uint32(index: Int): Long =
    (0..3).fold(0L) { sum, i -> sum or (unsigned(index + i).toLong() shl (8 * i)) }
