package com.virtualspace.media

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import java.lang.reflect.InvocationTargetException

/**
 * Read-only capability inspection.
 *
 * A positive platform capability result is not permission to create a virtual device:
 * that operation is separately protected by CREATE_VIRTUAL_DEVICE and OEM policy.
 */
data class CameraCapabilityReport(
    val deviceModel: String,
    val androidVersion: String,
    val apiLevel: Int,
    val hasCamera: Boolean,
    val hasFrontCamera: Boolean,
    val virtualDeviceManagerPresent: Boolean,
    val createVirtualDevicePermission: String,
    val existingVirtualDeviceCount: Int?,
    val existingVirtualCameraCount: Int?,
    val virtualCameraApi: String,
    val explanation: String
) {
    fun asText(): String = buildString {
        appendLine("Device: $deviceModel")
        appendLine("Android: $androidVersion (API $apiLevel)")
        appendLine("Camera hardware: ${if (hasCamera) "available" else "not declared"}")
        appendLine("Front camera: ${if (hasFrontCamera) "available" else "not declared"}")
        appendLine("Virtual Device Manager: ${if (virtualDeviceManagerPresent) "present" else "not exposed"}")
        appendLine("CREATE_VIRTUAL_DEVICE permission: $createVirtualDevicePermission")
        appendLine("Existing virtual devices: ${existingVirtualDeviceCount?.toString() ?: "not readable"}")
        appendLine("Existing devices with custom camera: ${existingVirtualCameraCount?.toString() ?: "not readable"}")
        appendLine("Virtual camera API: $virtualCameraApi")
        append(explanation)
    }
}

object CameraCapabilityProbe {
    private const val CREATE_VIRTUAL_DEVICE_PERMISSION =
        "android.permission.CREATE_VIRTUAL_DEVICE"

    fun inspect(context: Context): CameraCapabilityReport {
        val pm = context.packageManager
        val hasCamera = pm.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
        val hasFront = pm.hasSystemFeature(PackageManager.FEATURE_CAMERA_FRONT)
        val permissionGranted = context.checkSelfPermission(CREATE_VIRTUAL_DEVICE_PERMISSION) ==
            PackageManager.PERMISSION_GRANTED

        var managerPresent = false
        var deviceCount: Int? = null
        var customCameraCount: Int? = null
        var virtualCameraApi = "not confirmed by this Android build"
        var explanation = "This app currently supports local media preview only. VirtualDeviceManager availability does not grant permission to create virtual devices or publish a camera."

        try {
            val managerClass = Class.forName("android.companion.virtual.VirtualDeviceManager")
            val serviceMethod = Context::class.java.getMethod(
                "getSystemService",
                Class::class.java
            )
            val manager = serviceMethod.invoke(context, managerClass)

            if (manager == null) {
                virtualCameraApi = "VirtualDeviceManager service not enabled by system image"
                explanation = "The Android system image does not expose VirtualDeviceManager to this app."
            } else {
                managerPresent = true
                val devicesMethod = managerClass.getMethod("getVirtualDevices")
                val devices = devicesMethod.invoke(manager) as? List<*>
                if (devices != null) {
                    deviceCount = devices.size
                    customCameraCount = devices.count { device ->
                        if (device == null) return@count false
                        runCatching {
                            device.javaClass.getMethod("hasCustomCameraSupport")
                                .invoke(device) as? Boolean == true
                        }.getOrDefault(false)
                    }
                }

                // isVirtualCameraSupported() is not part of the Android 16/API 36 SDK.
                // It was added in a later SDK extension, so call it only when present.
                val supportMethod = managerClass.methods.firstOrNull {
                    it.name == "isVirtualCameraSupported" &&
                        it.parameterTypes.isEmpty() &&
                        java.lang.reflect.Modifier.isStatic(it.modifiers)
                }

                val platformSupport = if (supportMethod != null) {
                    runCatching { supportMethod.invoke(null) as? Boolean }.getOrNull()
                } else {
                    null
                }

                virtualCameraApi = when (platformSupport) {
                    true -> "platform reports virtual-camera support"
                    false -> "platform reports virtual-camera unsupported"
                    null -> if (customCameraCount != null && customCameraCount!! > 0) {
                        "custom camera present on an existing virtual device"
                    } else {
                        "support query unavailable; no existing custom-camera device detected"
                    }
                }

                explanation = when {
                    !permissionGranted ->
                        "VirtualDeviceManager is visible, but this app does not hold CREATE_VIRTUAL_DEVICE. A regular app cannot grant itself this protected permission."
                    platformSupport == true ->
                        "The platform reports support, but app permission, device policy, and a valid VirtualDevice configuration are still required. This probe does not create or publish a camera."
                    platformSupport == false ->
                        "The platform explicitly reports that virtual cameras are unsupported on this build."
                    else ->
                        "Android 16/API 36 does not expose the later isVirtualCameraSupported query. Existing-device inspection is informational only; it does not prove this app can create a virtual device."
                }
            }
        } catch (_: ClassNotFoundException) {
            virtualCameraApi = "VirtualDeviceManager API unavailable"
            explanation = "This system image does not provide the VirtualDeviceManager class."
        } catch (_: SecurityException) {
            virtualCameraApi = "blocked by platform permission or policy"
            explanation = "Android denied access to virtual-device information. Orbit cannot grant itself system-level permissions."
        } catch (_: NoSuchMethodException) {
            virtualCameraApi = "partial VirtualDeviceManager API"
            explanation = "The service exists, but this system image does not expose the expected inspection methods."
        } catch (_: InvocationTargetException) {
            virtualCameraApi = "platform query failed"
            explanation = "A platform virtual-device query failed. No camera was created or changed."
        } catch (_: ReflectiveOperationException) {
            virtualCameraApi = "could not query platform"
        } catch (_: LinkageError) {
            virtualCameraApi = "API not available in this system image"
        }

        return CameraCapabilityReport(
            deviceModel = Build.MODEL ?: "unknown",
            androidVersion = Build.VERSION.RELEASE ?: "unknown",
            apiLevel = Build.VERSION.SDK_INT,
            hasCamera = hasCamera,
            hasFrontCamera = hasFront,
            virtualDeviceManagerPresent = managerPresent,
            createVirtualDevicePermission = if (permissionGranted) "granted" else "not granted",
            existingVirtualDeviceCount = deviceCount,
            existingVirtualCameraCount = customCameraCount,
            virtualCameraApi = virtualCameraApi,
            explanation = explanation
        )
    }
}
