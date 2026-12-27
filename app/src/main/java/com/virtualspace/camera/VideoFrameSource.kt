package com.virtualspace.camera
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
class VideoFrameSource(private val context: Context, private val uri: Uri, private val intervalMs: Long = 33L) : CameraFrameSource {
    private val executor = Executors.newSingleThreadExecutor()
    private val running = AtomicBoolean(false)
    @Volatile private var retriever: MediaMetadataRetriever? = null
    override fun start(onFrame: (CameraFrame) -> Unit, onError: (Throwable) -> Unit) {
        if (!running.compareAndSet(false, true)) return
        executor.execute {
            var local: MediaMetadataRetriever? = null
            try {
                val r = MediaMetadataRetriever()
                local = r
                retriever = r
                r.setDataSource(context, uri)
                val durationUs = (r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L) * 1000L
                var timeUs = 0L
                while (running.get()) {
                    val frame: Bitmap? = r.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST)
                    if (frame != null) onFrame(CameraFrame(frame, timeUs, FrameSourceType.VIDEO))
                    if (durationUs > 0L && timeUs >= durationUs) timeUs = 0L else timeUs += intervalMs * 1000L
                    Thread.sleep(intervalMs)
                }
            } catch (t: Throwable) {
                if (running.get()) onError(t)
            } finally {
                runCatching { local?.release() }
                retriever = null
                running.set(false)
            }
        }
    }
    override fun stop() { running.set(false) }
}
