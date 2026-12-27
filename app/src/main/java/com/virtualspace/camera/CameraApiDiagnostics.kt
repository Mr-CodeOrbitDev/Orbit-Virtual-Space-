package com.virtualspace.camera
import android.content.Context
import android.hardware.camera2.CameraManager
import android.os.Build
data class CameraApiDiagnostics(val apiLevel: Int, val camera1Available: Boolean, val camera2Available: Boolean, val cameraIds: List<String>, val note: String) {
    fun asText(): String = buildString {
        appendLine("Android API: $apiLevel")
        appendLine("Camera1: ${if (camera1Available) "available" else "unavailable"}")
        appendLine("Camera2: ${if (camera2Available) "available" else "unavailable"}")
        appendLine("Camera IDs: ${cameraIds.joinToString().ifBlank { "none" }}")
        append(note)
    }
}
object CameraApiDiagnosticsProbe {
    fun inspect(context: Context): CameraApiDiagnostics {
        val ids = runCatching { (context.getSystemService(Context.CAMERA_SERVICE) as CameraManager).cameraIdList.toList() }.getOrDefault(emptyList())
        return CameraApiDiagnostics(Build.VERSION.SDK_INT, ids.isNotEmpty(), Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP && ids.isNotEmpty(), ids,
            "Physical camera inventory only. A normal Android 11 APK cannot register a camera HAL or intercept unrelated apps' Camera1/Camera2 calls.")
    }
}
