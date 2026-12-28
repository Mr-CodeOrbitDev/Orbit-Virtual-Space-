package com.virtualspace.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.MediaMetadataRetriever
import android.net.Uri
import java.io.Closeable
import kotlin.math.max

/**
 * Decodes a user-selected image/video into Camera1-compatible NV21 frames.
 * This is the media-source side only; it does not replace Android's camera provider
 * or intercept another app's Camera API calls.
 */
data class CameraFrame(val width: Int, val height: Int, val timestampMs: Long, val nv21: ByteArray)

class VirtualCameraMediaSource private constructor(
    private val retriever: MediaMetadataRetriever?,
    private val stillImage: Bitmap?,
    private val durationMs: Long,
    private val rotationDegrees: Int
) : Closeable {

    @Synchronized
    fun frameAt(positionMs: Long, loop: Boolean = true): CameraFrame? {
        val raw = if (retriever != null) {
            if (durationMs <= 0L) return null
            val normalized = if (loop) ((positionMs % durationMs) + durationMs) % durationMs
                else positionMs.coerceIn(0L, max(0L, durationMs - 1L))
            retriever.getFrameAtTime(normalized * 1_000L, MediaMetadataRetriever.OPTION_CLOSEST) ?: return null
        } else stillImage ?: return null

        val rotated = rotateIfNeeded(raw, rotationDegrees)
        val evenWidth = rotated.width and -2
        val evenHeight = rotated.height and -2
        if (evenWidth < 2 || evenHeight < 2) {
            if (rotated !== raw && rotated !== stillImage) rotated.recycle()
            if (raw !== stillImage) raw.recycle()
            return null
        }

        val normalizedBitmap = if (rotated.width != evenWidth || rotated.height != evenHeight) {
            Bitmap.createBitmap(rotated, 0, 0, evenWidth, evenHeight)
        } else rotated
        val bytes = Nv21Converter.fromBitmap(normalizedBitmap)
        val result = CameraFrame(evenWidth, evenHeight, positionMs, bytes)
        if (normalizedBitmap !== rotated && normalizedBitmap !== raw && normalizedBitmap !== stillImage) normalizedBitmap.recycle()
        if (rotated !== raw && rotated !== stillImage) rotated.recycle()
        if (raw !== stillImage) raw.recycle()
        return result
    }

    override fun close() {
        retriever?.release()
        if (stillImage?.isRecycled == false) stillImage.recycle()
    }

    private fun rotateIfNeeded(bitmap: Bitmap, degrees: Int): Bitmap {
        if (degrees % 360 == 0) return bitmap
        val matrix = Matrix().apply { postRotate(degrees.toFloat()) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    companion object {
        fun open(context: Context, uri: Uri): VirtualCameraMediaSource {
            val mime = context.contentResolver.getType(uri).orEmpty()
            if (mime.startsWith("video/")) {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(context, uri)
                    val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                    val rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
                    require(duration > 0L) { "Video duration could not be read." }
                    return VirtualCameraMediaSource(retriever, null, duration, rotation)
                } catch (error: Throwable) {
                    retriever.release()
                    throw error
                }
            }
            val image = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                ?: throw IllegalArgumentException("Selected image could not be decoded.")
            return VirtualCameraMediaSource(null, image, 0L, 0)
        }
    }
}

/** Converts ARGB pixels to NV21: Y plane followed by interleaved VU chroma. */
internal object Nv21Converter {
    fun fromBitmap(bitmap: Bitmap): ByteArray {
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        return fromArgb(bitmap.width, bitmap.height, pixels)
    }

    fun fromArgb(width: Int, height: Int, pixels: IntArray): ByteArray {
        require(width >= 2 && height >= 2 && width % 2 == 0 && height % 2 == 0) {
            "NV21 requires positive even image dimensions."
        }
        require(pixels.size >= width * height) { "ARGB pixel buffer is too small." }
        val output = ByteArray(width * height * 3 / 2)
        var yIndex = 0
        var uvIndex = width * height

        for (row in 0 until height) {
            for (column in 0 until width) {
                val color = pixels[row * width + column]
                val red = (color shr 16) and 0xFF
                val green = (color shr 8) and 0xFF
                val blue = color and 0xFF
                val y = ((66 * red + 129 * green + 25 * blue + 128) shr 8) + 16
                output[yIndex++] = y.coerceIn(0, 255).toByte()
            }
        }

        for (row in 0 until height step 2) {
            for (column in 0 until width step 2) {
                var red = 0
                var green = 0
                var blue = 0
                for (dy in 0..1) for (dx in 0..1) {
                    val color = pixels[(row + dy) * width + column + dx]
                    red += (color shr 16) and 0xFF
                    green += (color shr 8) and 0xFF
                    blue += color and 0xFF
                }
                red /= 4
                green /= 4
                blue /= 4
                val u = ((-38 * red - 74 * green + 112 * blue + 128) shr 8) + 128
                val v = ((112 * red - 94 * green - 18 * blue + 128) shr 8) + 128
                output[uvIndex++] = v.coerceIn(0, 255).toByte()
                output[uvIndex++] = u.coerceIn(0, 255).toByte()
            }
        }
        return output
    }
}
