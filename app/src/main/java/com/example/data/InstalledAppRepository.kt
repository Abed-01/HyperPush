package com.example.data

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import com.example.core.ShizukuShellExecutor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object AppTargetKey {
    const val USER_PRIMARY = 0
    const val USER_DUAL = 999

    fun of(packageName: String, userId: Int = USER_PRIMARY): String = "$userId:$packageName"

    fun parse(key: String): Pair<Int, String> {
        val idx = key.indexOf(':')
        if (idx > 0) {
            val parsedUser = key.substring(0, idx).toIntOrNull()
            val pkg = key.substring(idx + 1)
            if (parsedUser != null && pkg.isNotBlank()) {
                return parsedUser to pkg
            }
        }
        return USER_PRIMARY to key
    }

    fun normalize(rawKey: String): String {
        val (userId, pkg) = parse(rawKey)
        return of(pkg, userId)
    }
}

data class InstalledAppInfo(
    val packageName: String,
    val label: String,
    val icon: Drawable?,
    val iconBitmap: ImageBitmap? = null,
    val isUserInstalled: Boolean,
    val isDualApp: Boolean = false,
    val userId: Int = AppTargetKey.USER_PRIMARY
) {
    val uniqueKey: String
        get() = AppTargetKey.of(packageName, userId)
}

class InstalledAppRepository(private val context: Context) {

    private companion object {
        private const val ICON_SIZE_PX = 128
        private val iconBitmapCache = LruCache<String, ImageBitmap>(200)

        private fun getOrRasterizeIcon(packageName: String, drawable: Drawable?): ImageBitmap? {
            iconBitmapCache.get(packageName)?.let { return it }
            if (drawable == null) return null
            val rasterized = runCatching {
                drawable.toBitmap(width = ICON_SIZE_PX, height = ICON_SIZE_PX).asImageBitmap()
            }.getOrNull() ?: return null
            iconBitmapCache.put(packageName, rasterized)
            return rasterized
        }
    }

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
        val user0ByPackage = HashMap<String, InstalledAppInfo>()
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
            val iconBitmap = getOrRasterizeIcon(pkgName, icon)

            val item = InstalledAppInfo(
                packageName = pkgName,
                label = label,
                icon = icon,
                iconBitmap = iconBitmap,
                isUserInstalled = isUserApp,
                isDualApp = false,
                userId = AppTargetKey.USER_PRIMARY
            )
            user0ByPackage[pkgName] = item

            if (isUserApp) {
                userApps.add(item)
            } else {
                fallbackLaunchableApps.add(item)
            }
        }

        // Prefer user-installed / updated user-facing apps; if the device is a clean emulator
        // with few user-installed apps, include launchable launcher apps so users can guard them.
        val baseApps = if (userApps.size >= 4) {
            userApps
        } else {
            userApps + fallbackLaunchableApps
        }

        // Detect Xiaomi Dual Apps (--user 999) when Shizuku is linked
        val dualApps = if (ShizukuShellExecutor.isShizukuReady()) {
            ShizukuShellExecutor.listDualAppPackages()
                .filter { it != selfPackage }
                .map { pkgName ->
                    val primary = user0ByPackage[pkgName]
                    val baseLabel = primary?.label
                        ?: runCatching {
                            val info = pm.getApplicationInfo(pkgName, 0)
                            pm.getApplicationLabel(info).toString().trim()
                        }.getOrNull().takeUnless { it.isNullOrBlank() }
                        ?: pkgName
                    val icon = primary?.icon ?: runCatching {
                        pm.getApplicationIcon(pkgName)
                    }.getOrNull()
                    val iconBitmap = primary?.iconBitmap ?: getOrRasterizeIcon(pkgName, icon)

                    InstalledAppInfo(
                        packageName = pkgName,
                        label = "$baseLabel (Dual)",
                        icon = icon,
                        iconBitmap = iconBitmap,
                        isUserInstalled = true,
                        isDualApp = true,
                        userId = AppTargetKey.USER_DUAL
                    )
                }
        } else {
            emptyList()
        }

        val combined = baseApps + dualApps

        combined.sortedWith(
            compareByDescending<InstalledAppInfo> { it.isUserInstalled }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.label.removeSuffix(" (Dual)") }
                .thenBy { it.userId }
        )
    }
}
