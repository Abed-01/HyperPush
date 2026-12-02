package com.example.data

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class InstalledAppInfo(
    val packageName: String,
    val label: String,
    val icon: Drawable?,
    val isUserInstalled: Boolean
)

class InstalledAppRepository(private val context: Context) {

    suspend fun loadLaunchableApps(): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val selfPackage = context.packageName

        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(
                mainIntent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(mainIntent, PackageManager.MATCH_ALL)
        }

        val seenPackages = LinkedHashSet<String>()
        val userApps = mutableListOf<InstalledAppInfo>()
        val fallbackLaunchableApps = mutableListOf<InstalledAppInfo>()

        for (resolveInfo in resolveInfos) {
            val activityInfo = resolveInfo.activityInfo ?: continue
            val pkgName = activityInfo.packageName ?: continue
            if (pkgName == selfPackage || !seenPackages.add(pkgName)) continue

            val appInfo = activityInfo.applicationInfo
            val flags = appInfo?.flags ?: 0
            val isSystem = (flags and ApplicationInfo.FLAG_SYSTEM) != 0
            val isUpdatedSystem = (flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
            val isUserApp = !isSystem || isUpdatedSystem

            val label = runCatching {
                resolveInfo.loadLabel(pm).toString().trim()
            }.getOrNull().takeUnless { it.isNullOrBlank() } ?: pkgName

            val icon = runCatching {
                pm.getApplicationIcon(pkgName)
            }.getOrNull()

            val item = InstalledAppInfo(
                packageName = pkgName,
                label = label,
                icon = icon,
                isUserInstalled = isUserApp
            )

            if (isUserApp) {
                userApps.add(item)
            } else {
                fallbackLaunchableApps.add(item)
            }
        }

        // Prefer user-installed / updated user-facing apps; if the device is a clean emulator
        // with few user-installed apps, include launchable launcher apps so users can guard them.
        val combined = if (userApps.size >= 4) {
            userApps
        } else {
            userApps + fallbackLaunchableApps
        }

        combined.sortedWith(
            compareByDescending<InstalledAppInfo> { it.isUserInstalled }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.label }
        )
    }
}
