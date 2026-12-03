package com.example.data

import android.content.Context
import android.content.pm.PackageManager
import android.view.inputmethod.InputMethodManager
import com.example.core.ShizukuShellExecutor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class DebloatCategory {
    ALL,
    DAEMONS_ADS,
    CN_APPS,
    KEYBOARDS
}

data class DebloatAppItem(
    val packageName: String,
    val title: String,
    val description: String,
    val category: DebloatCategory,
    val isRemoved: Boolean
)

data class DebloatScanResult(
    val items: List<DebloatAppItem>,
    val hasAlternativeKeyboard: Boolean
)

/**
 * Curated, verified-safe China ROM bloatware catalog (100% reversible via `cmd package install-existing`).
 * Strictly excludes bootloop-critical packages (securitycenter, finddevice, systemui, miui.home,
 * xiaomi.account, miwallpaper, xmsf, gms, gsf).
 */
object CnDebloaterRepository {

    private data class CatalogEntry(
        val packageName: String,
        val title: String,
        val description: String,
        val category: DebloatCategory
    )

    private val CATALOG = listOf(
        // Daemons & Ads (7)
        CatalogEntry(
            packageName = "com.miui.analytics",
            title = "MIUI Analytics",
            description = "Xiaomi background telemetry and ad tracking daemon",
            category = DebloatCategory.DAEMONS_ADS
        ),
        CatalogEntry(
            packageName = "com.miui.systemAdSolution",
            title = "MSA System Ads",
            description = "MIUI System Ads injector across system menus",
            category = DebloatCategory.DAEMONS_ADS
        ),
        CatalogEntry(
            packageName = "com.miui.daemon",
            title = "MIUI Daemon",
            description = "Background diagnostics and usage collection service",
            category = DebloatCategory.DAEMONS_ADS
        ),
        CatalogEntry(
            packageName = "com.miui.bugreport",
            title = "MIUI Feedback & Bugreport",
            description = "Diagnostic log collector and feedback reporter",
            category = DebloatCategory.DAEMONS_ADS
        ),
        CatalogEntry(
            packageName = "com.miui.hybrid",
            title = "Quick Apps Engine",
            description = "Xiaomi Quick Apps runtime framework",
            category = DebloatCategory.DAEMONS_ADS
        ),
        CatalogEntry(
            packageName = "com.miui.hybrid.accessory",
            title = "Quick Apps Accessory",
            description = "Background companion service for Quick Apps",
            category = DebloatCategory.DAEMONS_ADS
        ),
        CatalogEntry(
            packageName = "com.xiaomi.ab",
            title = "Xiaomi A/B Experiment",
            description = "Remote feature flags and recommendation tests",
            category = DebloatCategory.DAEMONS_ADS
        ),

        // CN Apps (13)
        CatalogEntry(
            packageName = "com.xiaomi.mipicks",
            title = "GetApps Store",
            description = "Xiaomi China app marketplace and update prompts",
            category = DebloatCategory.CN_APPS
        ),
        CatalogEntry(
            packageName = "com.android.browser",
            title = "Mi Browser",
            description = "Preinstalled China browser with news feed pushes",
            category = DebloatCategory.CN_APPS
        ),
        CatalogEntry(
            packageName = "com.miui.personalassistant",
            title = "App Vault",
            description = "Left-screen China widget feed and card assistant",
            category = DebloatCategory.CN_APPS
        ),
        CatalogEntry(
            packageName = "com.miui.voiceassist",
            title = "XiaoAI Voice",
            description = "Chinese voice assistant service",
            category = DebloatCategory.CN_APPS
        ),
        CatalogEntry(
            packageName = "com.xiaomi.aiasst.vision",
            title = "XiaoAI Vision",
            description = "Chinese AI screen and camera scanner",
            category = DebloatCategory.CN_APPS
        ),
        CatalogEntry(
            packageName = "com.miui.contentextension",
            title = "Touch Assistant",
            description = "Chinese long-press text & image extractor",
            category = DebloatCategory.CN_APPS
        ),
        CatalogEntry(
            packageName = "com.miui.yellowpage",
            title = "Yellow Pages",
            description = "Chinese caller directory and business lookup",
            category = DebloatCategory.CN_APPS
        ),
        CatalogEntry(
            packageName = "com.miui.newhome",
            title = "MIUI Content Feed",
            description = "Swipe-up news and short-video discovery feed",
            category = DebloatCategory.CN_APPS
        ),
        CatalogEntry(
            packageName = "com.miui.video",
            title = "Mi Video",
            description = "Chinese video streaming client and ad pushes",
            category = DebloatCategory.CN_APPS
        ),
        CatalogEntry(
            packageName = "com.miui.player",
            title = "Mi Music",
            description = "Chinese online music player with promotions",
            category = DebloatCategory.CN_APPS
        ),
        CatalogEntry(
            packageName = "com.xiaomi.payment",
            title = "Mi Coin Payment",
            description = "China Xiaomi Coin billing module",
            category = DebloatCategory.CN_APPS
        ),
        CatalogEntry(
            packageName = "com.mipay.wallet",
            title = "Mi Wallet (CN)",
            description = "China transit cards and Mi Pay service",
            category = DebloatCategory.CN_APPS
        ),
        CatalogEntry(
            packageName = "com.miui.translation.kingsoft",
            title = "Kingsoft Translate",
            description = "Bundled Chinese translation engine",
            category = DebloatCategory.CN_APPS
        ),

        // Keyboards (3)
        CatalogEntry(
            packageName = "com.sohu.inputmethod.sogou.xiaomi",
            title = "Sogou IME (Xiaomi)",
            description = "Preinstalled Chinese Sogou keyboard",
            category = DebloatCategory.KEYBOARDS
        ),
        CatalogEntry(
            packageName = "com.baidu.input_mi",
            title = "Baidu IME (Xiaomi)",
            description = "Preinstalled Chinese Baidu keyboard",
            category = DebloatCategory.KEYBOARDS
        ),
        CatalogEntry(
            packageName = "com.iflytek.inputmethod.miui",
            title = "iFlytek IME (MIUI)",
            description = "Preinstalled Chinese iFlytek voice keyboard",
            category = DebloatCategory.KEYBOARDS
        )
    )

    val SAFE_DEBLOAT_ALLOWLIST: Set<String> = CATALOG.mapTo(LinkedHashSet()) { it.packageName }

    val KEYBOARD_PACKAGES: Set<String> = CATALOG
        .filter { it.category == DebloatCategory.KEYBOARDS }
        .mapTo(LinkedHashSet()) { it.packageName }

    private val KNOWN_GLOBAL_KEYBOARDS = setOf(
        "com.google.android.inputmethod.latin",
        "com.touchtype.swiftkey",
        "org.dslul.openboard.inputmethod.latin",
        "helium314.keyboard",
        "rkr.simplekeyboard.inputmethod",
        "com.samsung.android.honeyboard",
        "com.syntellia.fleksy.keyboard"
    )

    suspend fun scanDeviceBloatware(context: Context): DebloatScanResult = withContext(Dispatchers.IO) {
        val pm = context.packageManager

        val allKnownPkgs = LinkedHashSet<String>()
        val enabledPkgs = LinkedHashSet<String>()
        val disabledPkgs = LinkedHashSet<String>()

        // 1. Inspect via PackageManager (includes uninstalled system apps on user 0)
        runCatching {
            val apps = pm.getInstalledApplications(PackageManager.MATCH_UNINSTALLED_PACKAGES)
            for (info in apps) {
                allKnownPkgs.add(info.packageName)
            }
        }
        runCatching {
            val activeApps = pm.getInstalledApplications(0)
            for (info in activeApps) {
                allKnownPkgs.add(info.packageName)
                if (info.enabled) {
                    enabledPkgs.add(info.packageName)
                } else {
                    disabledPkgs.add(info.packageName)
                }
            }
        }

        // 2. Refine accurately with Shizuku pm queries if Shizuku is linked
        if (ShizukuShellExecutor.isShizukuReady()) {
            val allRes = ShizukuShellExecutor.exec("pm list packages -u", preferences = null, recordLog = false)
            if (allRes.success && allRes.output.isNotBlank()) {
                allRes.output.lineSequence()
                    .map { it.trim().removePrefix("package:").trim() }
                    .filter { it.isNotEmpty() }
                    .forEach { allKnownPkgs.add(it) }
            }

            val enabledRes = ShizukuShellExecutor.exec("pm list packages -e", preferences = null, recordLog = false)
            if (enabledRes.success && enabledRes.output.isNotBlank()) {
                enabledPkgs.clear()
                enabledRes.output.lineSequence()
                    .map { it.trim().removePrefix("package:").trim() }
                    .filter { it.isNotEmpty() }
                    .forEach { enabledPkgs.add(it) }
            }

            val disabledRes = ShizukuShellExecutor.exec("pm list packages -d", preferences = null, recordLog = false)
            if (disabledRes.success && disabledRes.output.isNotBlank()) {
                disabledRes.output.lineSequence()
                    .map { it.trim().removePrefix("package:").trim() }
                    .filter { it.isNotEmpty() }
                    .forEach { disabledPkgs.add(it) }
            }
        }

        val detectedItems = CATALOG.mapNotNull { entry ->
            if (entry.packageName !in allKnownPkgs) {
                null
            } else {
                val isRemoved = entry.packageName in disabledPkgs || entry.packageName !in enabledPkgs
                DebloatAppItem(
                    packageName = entry.packageName,
                    title = entry.title,
                    description = entry.description,
                    category = entry.category,
                    isRemoved = isRemoved
                )
            }
        }

        val hasAltKeyboard = detectAlternativeKeyboard(context, enabledPkgs)
        DebloatScanResult(
            items = detectedItems,
            hasAlternativeKeyboard = hasAltKeyboard
        )
    }

    private fun detectAlternativeKeyboard(
        context: Context,
        enabledPkgs: Set<String>
    ): Boolean {
        val imm = context.getSystemService(InputMethodManager::class.java)
        val hasEnabledNonCnIme = runCatching {
            imm?.enabledInputMethodList?.any { ime ->
                val pkg = ime.packageName
                pkg !in KEYBOARD_PACKAGES && pkg != "com.miui.securityinputmethod"
            } ?: false
        }.getOrDefault(false)
        if (hasEnabledNonCnIme) return true

        val hasInstalledNonCnIme = runCatching {
            imm?.inputMethodList?.any { ime ->
                val pkg = ime.packageName
                pkg !in KEYBOARD_PACKAGES && pkg != "com.miui.securityinputmethod"
            } ?: false
        }.getOrDefault(false)
        if (hasInstalledNonCnIme) return true

        return KNOWN_GLOBAL_KEYBOARDS.any { it in enabledPkgs }
    }
}
