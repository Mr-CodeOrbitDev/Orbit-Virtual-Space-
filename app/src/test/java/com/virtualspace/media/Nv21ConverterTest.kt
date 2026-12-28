package com.virtualspace.media

import android.graphics.Bitmap
import android.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Test

class Nv21ConverterTest {
    @Test
    fun blackTwoByTwoBitmapProducesSixByteNv21Frame() {
        val bitmap = Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(Color.BLACK)
        val frame = Nv21Converter.fromBitmap(bitmap)
        assertEquals(6, frame.size)
        for (index in 0..3) assertEquals(16, frame[index].toInt() and 0xFF)
        assertEquals(128, frame[4].toInt() and 0xFF)
        assertEquals(128, frame[5].toInt() and 0xFF)
        bitmap.recycle()
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsOddWidthForNv21() {
        val bitmap = Bitmap.createBitmap(3, 2, Bitmap.Config.ARGB_8888)
        Nv21Converter.fromBitmap(bitmap)
    }
}
