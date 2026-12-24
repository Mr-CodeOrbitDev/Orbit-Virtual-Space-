package com.virtualspace.media

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build

data class CameraCapabilityReport(
    val androidVersion: String,
    val hasCamera: Boolean,
    val hasFrontCamera: Boolean,
    val virtualDeviceManagerPresent: Boolean,
    val virtualCameraApi: String,
    val explanation: String
) {
    fun asText(): String = buildString {
        appendLine("Android: $androidVersion")
        appendLine("Camera hardware: ${if (hasCamera) "available" else "not declared"}")
        appendLine("Front camera: ${if (hasFrontCamera) "available" else "not declared"}")
        appendLine("Virtual Device Manager: ${if (virtualDeviceManagerPresent) "present" else "not exposed"}")
        appendLine("Virtual camera capability: $virtualCameraApi")
        append(explanation)
    }
}

object CameraCapabilityProbe {
    fun inspect(context: Context): CameraCapabilityReport {
        val pm = context.packageManager
        val hasCamera = pm.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
        val hasFront = pm.hasSystemFeature(PackageManager.FEATURE_CAMERA_FRONT)

        var managerPresent = false
        var virtualCameraApi = "not confirmed on this device"
        var explanation = "This app can preview selected media locally. A system-wide virtual camera requires Android's VirtualDeviceManager and virtual-camera HAL support; ordinary apps cannot install or start a camera HAL."

        try {
            val managerClass = Class.forName("android.companion.virtual.VirtualDeviceManager")
            val serviceMethod = Context::class.java.getMethod("getSystemService", Class::class.java)
            val manager = serviceMethod.invoke(context, managerClass)
            managerPresent = manager != null

            val supportMethod = managerClass.methods.firstOrNull {
                it.name == "isVirtualCameraSupported" && it.parameterTypes.isEmpty()
            }
            if (supportMethod != null) {
                val supported = supportMethod.invoke(null) as? Boolean
                virtualCameraApi = when (supported) {
                    true -> "platform reports supported"
                    false -> "platform reports unsupported"
                    null -> "API present; support result unavailable"
                }
                explanation = if (supported == true) {
                    "The platform reports virtual-camera support. Creating and publishing a camera still depends on the device's platform permissions and VirtualDevice configuration."
                } else {
                    "The platform does not report usable virtual-camera support for this app/device."
                }
            } else if (managerPresent) {
                virtualCameraApi = "manager present; support API unavailable"
                explanation = "VirtualDeviceManager is exposed, but this Android build does not expose the virtual-camera capability query used by this app."
            }
        } catch (_: ClassNotFoundException) {
            virtualCameraApi = "VirtualDeviceManager API unavailable"
        } catch (_: SecurityException) {
            virtualCameraApi = "blocked by platform permission"
            explanation = "Android blocked access to the virtual-device service. This app cannot grant itself system-level permissions."
        } catch (_: ReflectiveOperationException) {
            virtualCameraApi = "could not query platform"
        } catch (_: LinkageError) {
            virtualCameraApi = "API not available in this system image"
        }

        return CameraCapabilityReport(
            androidVersion = Build.VERSION.RELEASE ?: "unknown",
            hasCamera = hasCamera,
            hasFrontCamera = hasFront,
            virtualDeviceManagerPresent = managerPresent,
            virtualCameraApi = virtualCameraApi,
            explanation = explanation
        )
    }
}
