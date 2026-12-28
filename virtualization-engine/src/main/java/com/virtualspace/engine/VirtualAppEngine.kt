package com.virtualspace.engine

import android.net.Uri

/**
 * Stable boundary between Orbit's UI and a future embedded virtualization runtime.
 *
 * This API does not itself virtualize, clone, or launch third-party applications.
 * Implementations must only operate on APKs explicitly selected by the device owner.
 */
interface VirtualAppEngine {
    fun status(): EngineStatus

    suspend fun install(apkUri: Uri): EngineOperationResult

    fun installedApps(): List<VirtualAppInfo>

    fun launch(packageName: String): EngineOperationResult

    fun stop(packageName: String): EngineOperationResult

    fun uninstall(packageName: String): EngineOperationResult
}

enum class EngineAvailability {
    NOT_PORTED,
    READY,
    DEGRADED
}

data class EngineStatus(
    val availability: EngineAvailability,
    val engineName: String,
    val detail: String
) {
    val canRunVirtualApps: Boolean
        get() = availability == EngineAvailability.READY
}

data class VirtualAppInfo(
    val packageName: String,
    val label: String,
    val versionName: String? = null
)

sealed interface EngineOperationResult {
    data object Success : EngineOperationResult
    data class Unsupported(val reason: String) : EngineOperationResult
    data class Failure(val reason: String) : EngineOperationResult
}

/**
 * Safe default until the CodeOrbit-CAM runtime has been ported and validated.
 * It fails closed rather than silently launching an app in the host profile.
 */
class UnavailableVirtualAppEngine : VirtualAppEngine {
    override fun status() = EngineStatus(
        availability = EngineAvailability.NOT_PORTED,
        engineName = "CodeOrbit-CAM / VirtualApp",
        detail = "Runtime source is under Android 16 compatibility port; virtual app execution is not enabled."
    )

    override suspend fun install(apkUri: Uri) =
        EngineOperationResult.Unsupported("Virtual APK installation is unavailable until the runtime port is complete.")

    override fun installedApps(): List<VirtualAppInfo> = emptyList()

    override fun launch(packageName: String) =
        EngineOperationResult.Unsupported("Virtual app launch is unavailable; no host-profile fallback is performed.")

    override fun stop(packageName: String) =
        EngineOperationResult.Unsupported("No virtual process runtime is currently connected.")

    override fun uninstall(packageName: String) =
        EngineOperationResult.Unsupported("Virtual app uninstall is unavailable until the runtime port is complete.")
}

object VirtualAppEngineProvider {
    fun create(): VirtualAppEngine = UnavailableVirtualAppEngine()
}
