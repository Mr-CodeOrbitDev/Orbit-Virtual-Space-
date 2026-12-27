package com.virtualspace.camera

import android.content.Context
import android.hardware.camera2.CameraManager
import android.os.Build

data class CameraApiDiagnostics(
    val apiLevel: Int,
    val hasPhysicalCameraIds: Boolean,
    val camera2ApiLevelAvailable: Boolean,
    val cameraIds: List<String>,
    val note: String
) {
    fun asText(): String = buildString {
        appendLine("Android API: $apiLevel")
        appendLine("Physical camera inventory: ${if (hasPhysicalCameraIds) "available" else "unavailable"}")
        appendLine("Camera2 framework: ${if (camera2ApiLevelAvailable) "available (API 21+)" else "unavailable"}")
        appendLine("Camera IDs: ${cameraIds.joinToString().ifBlank { "none" }}")
        append(note)
    }
}

object CameraApiDiagnosticsProbe {
    fun inspect(context: Context): CameraApiDiagnostics {
        val ids = runCatching {
            (context.getSystemService(Context.CAMERA_SERVICE) as CameraManager)
                .cameraIdList
                .toList()
        }.getOrDefault(emptyList())

        val camera2ApiAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP
        return CameraApiDiagnostics(
            apiLevel = Build.VERSION.SDK_INT,
            hasPhysicalCameraIds = ids.isNotEmpty(),
            camera2ApiLevelAvailable = camera2ApiAvailable,
            cameraIds = ids,
            note = "Camera IDs indicate enumerated hardware only; they do not prove that a camera can be opened or that Camera1 calls work. A regular Android app cannot register a camera HAL or intercept unrelated apps' camera calls."
        )
    }
}
