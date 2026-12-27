package com.virtualspace.camera
import android.graphics.Bitmap
interface CameraFrameSource : AutoCloseable {
    fun start(onFrame: (CameraFrame) -> Unit, onError: (Throwable) -> Unit = {})
    fun stop()
    override fun close() = stop()
}
class StillImageFrameSource(private val bitmap: Bitmap) : CameraFrameSource {
    @Volatile private var running = false
    override fun start(onFrame: (CameraFrame) -> Unit, onError: (Throwable) -> Unit) {
        running = true
        if (running) onFrame(CameraFrame(bitmap, 0L, FrameSourceType.IMAGE))
    }
    override fun stop() { running = false }
}
