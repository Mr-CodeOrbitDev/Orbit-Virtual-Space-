package com.virtualspace.camera
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
object CameraSourceRouter {
    fun fromImage(bitmap: Bitmap): CameraFrameSource = StillImageFrameSource(bitmap)
    fun fromVideo(context: Context, uri: Uri): CameraFrameSource = VideoFrameSource(context.applicationContext, uri)
}
