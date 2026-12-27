package com.virtualspace.camera
import android.graphics.Bitmap
data class CameraFrame(val bitmap: Bitmap, val presentationTimeUs: Long, val source: FrameSourceType)
enum class FrameSourceType { IMAGE, VIDEO, TEST_PATTERN }
