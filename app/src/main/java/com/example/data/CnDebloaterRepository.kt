package com.example.data

import android.content.Context
import com.example.core.RomDetector
import com.example.core.RomProfile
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
    val isRemoved: Boolean = false,
    // [DEMO 1] Multi-brand ROM profile for catalog filtering
    val romProfile: RomProfile = RomProfile.XIAOMI_HYPEROS_CN
)

data class DebloatScanResult(
    val items: List<DebloatAppItem>,
    val hasAlternativeKeyboard: Boolean
)

/**
 * [DEMO 1] Multi-Brand CN Debloater Catalog.
 * Safely lists Chinese OEM ad/telemetry daemons, preloaded China-only bloatware, and bundled
 * Chinese IMEs across Xiaomi HyperOS CN, Vivo/iQOO OriginOS CN, Oppo/OnePlus/Realme ColorOS CN,
 * and Honor MagicOS CN.
 */
object CnDebloaterRepository {

    private data class CatalogSeed(
        val packageName: String,
        val title: String,
        val description: String,
        val category: DebloatCategory,
        val romProfile: RomProfile
    )

    // [DEMO 1] Multi-brand catalog items
    private val ALL_CATALOG_SEEDS: List<CatalogSeed> = listOf(
        // Xiaomi / Redmi / POCO (HyperOS CN)
        CatalogSeed(
            packageName = "com.miui.systemAdSolution",
            title = "MSA System Ads",
            description = "Xiaomi system-wide ad injection daemon",
            category = DebloatCategory.DAEMONS_ADS,
            romProfile = RomProfile.XIAOMI_HYPEROS_CN
        ),
        CatalogSeed(
            packageName = "com.miui.analytics",
            title = "MIUI Analytics",
            description = "Background telemetry & ad tracking service",
            category = DebloatCategory.DAEMONS_ADS,
            romProfile = RomProfile.XIAOMI_HYPEROS_CN
        ),
        CatalogSeed(
            packageName = "com.miui.hybrid",
            title = "Quick Apps Service",
            description = "Chinese Quick-App silent web container launcher",
            category = DebloatCategory.DAEMONS_ADS,
            romProfile = RomProfile.XIAOMI_HYPEROS_CN
        ),
        CatalogSeed(
            packageName = "com.xiaomi.joyose",
            title = "Joyose Cloud Limiter",
            description = "Cloud thermal & FPS throttling telemetry daemon",
            category = DebloatCategory.DAEMONS_ADS,
            romProfile = RomProfile.XIAOMI_HYPEROS_CN
        ),
        CatalogSeed(
            packageName = "com.miui.daemon",
            title = "MIUI Diagnostics Daemon",
            description = "Continuous background usage collection service",
            category = DebloatCategory.DAEMONS_ADS,
            romProfile = RomProfile.XIAOMI_HYPEROS_CN
        ),
        CatalogSeed(
            packageName = "com.miui.voiceassist",
            title = "XiaoAi Voice Assistant",
            description = "Chinese-only XiaoAi voice wake & assistant app",
            category = DebloatCategory.CN_APPS,
            romProfile = RomProfile.XIAOMI_HYPEROS_CN
        ),
        CatalogSeed(
            packageName = "com.miui.personalassistant",
            title = "App Vault CN (-1 Screen)",
            description = "China widgets, news feed & promotional cards",
            category = DebloatCategory.CN_APPS,
            romProfile = RomProfile.XIAOMI_HYPEROS_CN
        ),
        CatalogSeed(
            packageName = "com.android.browser",
            title = "Xiaomi CN Browser",
            description = "Stock Chinese browser with news feeds & link hijacking",
            category = DebloatCategory.CN_APPS,
            romProfile = RomProfile.XIAOMI_HYPEROS_CN
        ),
        CatalogSeed(
            packageName = "com.xiaomi.gamecenter.sdk.service",
            title = "Xiaomi Game Center SDK",
            description = "Background CN game login & payment overlay service",
            category = DebloatCategory.CN_APPS,
            romProfile = RomProfile.XIAOMI_HYPEROS_CN
        ),
        CatalogSeed(
            packageName = "com.mipay.wallet",
            title = "Mi Pay China Wallet",
            description = "China banking, transit cards & promotional wallet",
            category = DebloatCategory.CN_APPS,
            romProfile = RomProfile.XIAOMI_HYPEROS_CN
        ),
        CatalogSeed(
            packageName = "com.sohu.inputmethod.sogou.xiaomi",
            title = "Sogou Keyboard for Xiaomi",
            description = "Bundled Chinese IME with cloud telemetry",
            category = DebloatCategory.KEYBOARDS,
            romProfile = RomProfile.XIAOMI_HYPEROS_CN
        ),
        CatalogSeed(
            packageName = "com.baidu.input_mi",
            title = "Baidu Keyboard for Xiaomi",
            description = "Bundled Baidu Chinese IME",
            category = DebloatCategory.KEYBOARDS,
            romProfile = RomProfile.XIAOMI_HYPEROS_CN
        ),
        CatalogSeed(
            packageName = "com.iflytek.inputmethod.miui",
            title = "iFlytek Keyboard for Xiaomi",
            description = "Bundled iFlytek voice & Pinyin IME",
            category = DebloatCategory.KEYBOARDS,
            romProfile = RomProfile.XIAOMI_HYPEROS_CN
        ),

        // Vivo / iQOO (OriginOS CN)
        CatalogSeed(
            packageName = "com.vivo.hiboard",
            title = "OriginOS Jovi Home (-1 Screen)",
            description = "Chinese smart cards, feeds & promotional widgets",
            category = DebloatCategory.CN_APPS,
            romProfile = RomProfile.VIVO_ORIGINOS_CN
        ),
        CatalogSeed(
            packageName = "com.vivo.agent",
            title = "Jovi Voice & AI Agent",
            description = "Chinese-only Jovi voice assistant service",
            category = DebloatCategory.CN_APPS,
            romProfile = RomProfile.VIVO_ORIGINOS_CN
        ),
        CatalogSeed(
            packageName = "com.vivo.browser",
            title = "Vivo CN Browser",
            description = "Stock Vivo Chinese browser with feed notifications",
            category = DebloatCategory.CN_APPS,
            romProfile = RomProfile.VIVO_ORIGINOS_CN
        ),
        CatalogSeed(
            packageName = "com.vivo.game",
            title = "Vivo CN Game Center",
            description = "Preloaded Chinese game store & promotional popups",
            category = DebloatCategory.CN_APPS,
            romProfile = RomProfile.VIVO_ORIGINOS_CN
        ),
        CatalogSeed(
            packageName = "com.vivo.wallet",
            title = "Vivo Pay CN Wallet",
            description = "China domestic NFC transit & payment wallet",
            category = DebloatCategory.CN_APPS,
            romProfile = RomProfile.VIVO_ORIGINOS_CN
        ),
        CatalogSeed(
            packageName = "com.vivo.hybrid",
            title = "Vivo Quick Apps",
            description = "Silent Chinese Quick-App web container daemon",
            category = DebloatCategory.DAEMONS_ADS,
            romProfile = RomProfile.VIVO_ORIGINOS_CN
        ),
        CatalogSeed(
            packageName = "com.sohu.inputmethod.sogou.vivo",
            title = "Sogou Keyboard for Vivo",
            description = "Bundled Chinese Sogou IME for OriginOS",
            category = DebloatCategory.KEYBOARDS,
            romProfile = RomProfile.VIVO_ORIGINOS_CN
        ),
        CatalogSeed(
            packageName = "com.baidu.input_vivo",
            title = "Baidu Keyboard for Vivo",
            description = "Bundled Chinese Baidu IME for OriginOS",
            category = DebloatCategory.KEYBOARDS,
            romProfile = RomProfile.VIVO_ORIGINOS_CN
        ),

        // Oppo / OnePlus / Realme (ColorOS CN)
        CatalogSeed(
            packageName = "com.heytap.browser",
            title = "HeyTap CN Browser",
            description = "Stock ColorOS browser with daily news spam & link hijack",
            category = DebloatCategory.CN_APPS,
            romProfile = RomProfile.OPPO_COLOROS_CN
        ),
        CatalogSeed(
            packageName = "com.heytap.speechassist",
            title = "Breeno Voice Assistant",
            description = "Chinese-only Breeno voice & screen assistant",
            category = DebloatCategory.CN_APPS,
            romProfile = RomProfile.OPPO_COLOROS_CN
        ),
        CatalogSeed(
            packageName = "com.nearme.instant.platform",
            title = "ColorOS Quick Apps",
            description = "Chinese Quick-App silent redirect runtime",
            category = DebloatCategory.DAEMONS_ADS,
            romProfile = RomProfile.OPPO_COLOROS_CN
        ),
        CatalogSeed(
            packageName = "com.nearme.gamecenter",
            title = "HeyTap Game Center CN",
            description = "Chinese game store & promotional push service",
            category = DebloatCategory.CN_APPS,
            romProfile = RomProfile.OPPO_COLOROS_CN
        ),
        CatalogSeed(
            packageName = "com.finshell.wallet",
            title = "Oppo Pay CN Wallet",
            description = "China domestic wallet & financial ads",
            category = DebloatCategory.CN_APPS,
            romProfile = RomProfile.OPPO_COLOROS_CN
        ),
        CatalogSeed(
            packageName = "com.opos.ads",
            title = "ColorOS System Ads",
            description = "System ad delivery & attribution service",
            category = DebloatCategory.DAEMONS_ADS,
            romProfile = RomProfile.OPPO_COLOROS_CN
        ),
        CatalogSeed(
            packageName = "com.sohu.inputmethod.sogouoem",
            title = "Sogou Keyboard OEM",
            description = "Bundled Chinese Sogou IME for ColorOS",
            category = DebloatCategory.KEYBOARDS,
            romProfile = RomProfile.OPPO_COLOROS_CN
        ),
        CatalogSeed(
            packageName = "com.baidu.input_oppo",
            title = "Baidu Keyboard for ColorOS",
            description = "Bundled Chinese Baidu IME for ColorOS",
            category = DebloatCategory.KEYBOARDS,
            romProfile = RomProfile.OPPO_COLOROS_CN
        ),

        // Honor (MagicOS CN)
        CatalogSeed(
            packageName = "com.hihonor.hiboard",
            title = "YOYO Suggestions (-1 Screen)",
            description = "MagicOS Chinese negative-one screen & promotional cards",
            category = DebloatCategory.CN_APPS,
            romProfile = RomProfile.HONOR_MAGICOS_CN
        ),
        CatalogSeed(
            packageName = "com.hihonor.voiceassistant",
            title = "YOYO Voice Assistant",
            description = "Chinese-only YOYO voice wake & assistant",
            category = DebloatCategory.CN_APPS,
            romProfile = RomProfile.HONOR_MAGICOS_CN
        ),
        CatalogSeed(
            packageName = "com.hihonor.browser",
            title = "Honor CN Browser",
            description = "Stock Honor Chinese browser with news notifications",
            category = DebloatCategory.CN_APPS,
            romProfile = RomProfile.HONOR_MAGICOS_CN
        ),
        CatalogSeed(
            packageName = "com.hihonor.fastapp",
            title = "Honor Quick Apps",
            description = "Chinese Quick-App runtime daemon",
            category = DebloatCategory.DAEMONS_ADS,
            romProfile = RomProfile.HONOR_MAGICOS_CN
        ),
        CatalogSeed(
            packageName = "com.hihonor.gamecenter",
            title = "Honor CN Game Center",
            description = "China domestic game hub & promotional alerts",
            category = DebloatCategory.CN_APPS,
            romProfile = RomProfile.HONOR_MAGICOS_CN
        ),
        CatalogSeed(
            packageName = "com.hihonor.wallet",
            title = "Honor Pay CN Wallet",
            description = "China transit cards & financial services wallet",
            category = DebloatCategory.CN_APPS,
            romProfile = RomProfile.HONOR_MAGICOS_CN
        ),
        CatalogSeed(
            packageName = "com.baidu.input_hihonor",
            title = "Baidu Keyboard for Honor",
            description = "Bundled Chinese Baidu IME for MagicOS",
            category = DebloatCategory.KEYBOARDS,
            romProfile = RomProfile.HONOR_MAGICOS_CN
        )
    )

    val SAFE_DEBLOAT_ALLOWLIST: Set<String> = ALL_CATALOG_SEEDS.map { it.packageName }.toSet()

    private val ALTERNATIVE_KEYBOARDS: List<String> = listOf(
        "com.google.android.inputmethod.latin", // Gboard
        "com.touchtype.swiftkey",              // Microsoft SwiftKey
        "org.futo.inputmethod.latin",          // FUTO Keyboard
        "dev.patrickgold.florisboard",         // FlorisBoard
        "rkr.simplekeyboard.inputmethod",      // Simple Keyboard
        "helium314.keyboard"                   // HeliBoard
    )

    fun catalogForProfile(profile: RomProfile): List<DebloatAppItem> {
        val targetProfile = if (profile == RomProfile.GLOBAL_ANDROID) {
            RomProfile.XIAOMI_HYPEROS_CN
        } else {
            profile
        }
        return ALL_CATALOG_SEEDS
            .filter { it.romProfile == targetProfile }
            .map { seed ->
                DebloatAppItem(
                    packageName = seed.packageName,
                    title = seed.title,
                    description = seed.description,
                    category = seed.category,
                    isRemoved = false,
                    romProfile = seed.romProfile
                )
            }
    }

    suspend fun scanDeviceBloatware(context: Context): DebloatScanResult =
        withContext(Dispatchers.IO) {
            val detectedProfile = RomDetector.detect(context).profile
            val baseCatalog = catalogForProfile(detectedProfile)

            val hasAltKeyboard = ALTERNATIVE_KEYBOARDS.any { pkg ->
                ShizukuShellExecutor.isPackageInstalledAndEnabled(context, pkg)
            }

            val scannedItems = baseCatalog.map { item ->
                val isCurrentlyEnabled = ShizukuShellExecutor.isPackageInstalledAndEnabled(
                    context = context,
                    pkg = item.packageName
                )
                item.copy(isRemoved = !isCurrentlyEnabled)
            }

            DebloatScanResult(
                items = scannedItems,
                hasAlternativeKeyboard = hasAltKeyboard
            )
        }
}
