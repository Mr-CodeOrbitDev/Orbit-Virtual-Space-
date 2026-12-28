package com.virtualspace.media

import org.junit.Assert.assertEquals
import org.junit.Test

class Nv21ConverterTest {
    @Test
    fun blackTwoByTwoArgbProducesSixByteNv21Frame() {
        val black = 0xFF000000.toInt()
        val frame = Nv21Converter.fromArgb(2, 2, intArrayOf(black, black, black, black))
        assertEquals(6, frame.size)
        for (index in 0..3) assertEquals(16, frame[index].toInt() and 0xFF)
        assertEquals(128, frame[4].toInt() and 0xFF)
        assertEquals(128, frame[5].toInt() and 0xFF)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsOddWidthForNv21() {
        Nv21Converter.fromArgb(3, 2, IntArray(6))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsShortArgbBuffer() {
        Nv21Converter.fromArgb(2, 2, IntArray(3))
    }
}
