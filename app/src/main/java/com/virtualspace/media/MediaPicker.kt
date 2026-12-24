package com.virtualspace.media

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns

data class PickedMedia(val uri: Uri, val displayName: String, val isVideo: Boolean)

object MediaPicker {
    fun describe(context: Context, uri: Uri): PickedMedia {
        val name = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            } ?: "Selected media"
        val type = context.contentResolver.getType(uri).orEmpty()
        return PickedMedia(uri, name, type.startsWith("video/"))
    }
}
