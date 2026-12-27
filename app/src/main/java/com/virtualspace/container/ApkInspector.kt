package com.virtualspace.container

import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import java.io.File
import java.io.FileOutputStream

object ApkInspector {
    fun inspect(context: Context, uri: Uri): String {
        val temp = File.createTempFile("apk-inspection-", ".apk", context.cacheDir)
        return try {
            val input = context.contentResolver.openInputStream(uri)
                ?: error("ফাইল পড়া যায়নি")
            input.use { source ->
                FileOutputStream(temp).use { destination ->
                    source.copyTo(destination)
                }
            }

            @Suppress("DEPRECATION")
            val info = if (Build.VERSION.SDK_INT >= 33) {
                context.packageManager.getPackageArchiveInfo(
                    temp.absolutePath,
                    PackageManager.PackageInfoFlags.of(PackageManager.GET_ACTIVITIES.toLong())
                )
            } else {
                context.packageManager.getPackageArchiveInfo(
                    temp.absolutePath,
                    PackageManager.GET_ACTIVITIES
                )
            }

            if (info == null) {
                "APK metadata পড়া যায়নি।"
            } else {
                buildString {
                    appendLine("Package: ${info.packageName}")
                    appendLine("Version: ${info.versionName ?: "unknown"}")
                    appendLine(
                        "Version code: ${
                            if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else info.versionCode
                        }"
                    )
                    append("Activities: ${info.activities?.size ?: 0}")
                }
            }
        } catch (e: Exception) {
            "ত্রুটি: ${e.message ?: "অজানা সমস্যা"}"
        } finally {
            temp.delete()
        }
    }
}
