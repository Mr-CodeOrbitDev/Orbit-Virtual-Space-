package com.virtualspace.container

import android.content.Context
import android.net.Uri
import android.content.pm.PackageManager
import android.os.Build

object ApkInspector {
    fun inspect(context: Context, uri: Uri): String {
        val temp = java.io.File(context.cacheDir, "selected-inspection.apk")
        return try {
            context.contentResolver.openInputStream(uri).use { input ->
                requireNotNull(input) { "ফাইল পড়া যায়নি" }.copyTo(temp.outputStream())
            }
            @Suppress("DEPRECATION")
            val info = if (Build.VERSION.SDK_INT >= 33) {
                context.packageManager.getPackageArchiveInfo(
                    temp.absolutePath,
                    PackageManager.PackageInfoFlags.of(PackageManager.GET_ACTIVITIES.toLong())
                )
            } else {
                context.packageManager.getPackageArchiveInfo(
                    temp.absolutePath, PackageManager.GET_ACTIVITIES
                )
            }
            if (info == null) "APK metadata পড়া যায়নি।" else buildString {
                appendLine("Package: ${info.packageName}")
                appendLine("Version: ${info.versionName ?: "unknown"}")
                appendLine("Version code: ${if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else info.versionCode}")
                appendLine("Activities: ${info.activities?.size ?: 0}")
            }
        } catch (e: Exception) {
            "ত্রুটি: ${e.message}"
        } finally {
            temp.delete()
        }
    }
}
