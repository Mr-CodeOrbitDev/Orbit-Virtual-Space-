package com.virtualspace.container

import android.content.Context
import android.content.Intent

/**
 * Lists launcher-visible apps only. This does not claim to clone or sandbox them.
 * Android package visibility is constrained through the matching <queries> entry
 * in the manifest.
 */
data class InstalledApp(
    val packageName: String,
    val label: String
)

object InstalledAppRepository {
    fun load(context: Context): List<InstalledApp> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return context.packageManager.queryIntentActivities(intent, 0)
            .asSequence()
            .mapNotNull { resolve ->
                val activity = resolve.activityInfo ?: return@mapNotNull null
                if (activity.packageName == context.packageName) return@mapNotNull null
                InstalledApp(
                    packageName = activity.packageName,
                    label = resolve.loadLabel(context.packageManager)?.toString()
                        ?.takeIf { it.isNotBlank() } ?: activity.packageName
                )
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
            .toList()
    }

    fun launch(context: Context, app: InstalledApp): Boolean {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(app.packageName)
            ?: return false
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(launchIntent)
        return true
    }
}
