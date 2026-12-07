package com.example.core

import android.content.Context
import android.os.Build

enum class RomType(val badgeLabel: String) {
    CHINA("CN"),
    GLOBAL("GLOBAL")
}

// [DEMO 1] Auto Multi-Brand China ROM Detection & Adaptation
enum class RomProfile(
    val badgeLabel: String,
    val displayLabel: String,
    val isChinaRom: Boolean
) {
    XIAOMI_HYPEROS_CN(
        badgeLabel = "XIAOMI CN",
        displayLabel = "Xiaomi CN",
        isChinaRom = true
    ),
    VIVO_ORIGINOS_CN(
        badgeLabel = "VIVO CN",
        displayLabel = "Vivo OriginOS CN",
        isChinaRom = true
    ),
    OPPO_COLOROS_CN(
        badgeLabel = "COLOROS CN",
        displayLabel = "ColorOS CN",
        isChinaRom = true
    ),
    HONOR_MAGICOS_CN(
        badgeLabel = "MAGICOS CN",
        displayLabel = "Honor MagicOS CN",
        isChinaRom = true
    ),
    GLOBAL_ANDROID(
        badgeLabel = "GLOBAL",
        displayLabel = "Global ROM",
        isChinaRom = false
    )
}

data class RomInfo(
    val type: RomType,
    val profile: RomProfile,
    val label: String,
    val detail: String,
    val hasGms: Boolean
)

/**
 * Automatically detects whether the device is running a China ROM across major OEMs
 * (Xiaomi/Redmi/POCO HyperOS CN, Vivo/iQOO OriginOS CN, Oppo/OnePlus/Realme ColorOS CN,
 * Honor MagicOS CN) vs a Global / AOSP ROM.
 */
object RomDetector {

    private const val PKG_XIAOMI_MARKET = "com.xiaomi.market"
    private const val PKG_VIVO_APPSTORE = "com.bbk.appstore"
    private const val PKG_OPPO_MARKET = "com.heytap.market"
    private const val PKG_HONOR_MARKET = "com.hihonor.appmarket"
    private const val PKG_GMS = "com.google.android.gms"

    fun detect(context: Context): RomInfo {
        val manufacturer = Build.MANUFACTURER.orEmpty().lowercase()
        val brand = Build.BRAND.orEmpty().lowercase()

        val miuiVersion = getSystemProperty("ro.miui.ui.version.name")
        val miuiRegion = getSystemProperty("ro.miui.region")
        val modDevice = getSystemProperty("ro.product.mod_device")
        val vivoOsVersion = getSystemProperty("ro.vivo.os.version")
        val oplusRomVersion = getSystemProperty("ro.build.version.oplusrom")
        val magicOsVersion = getSystemProperty("ro.build.version.magic")
        val cscCountry = getSystemProperty("ro.csc.countryiso_code")
        val localeRegion = getSystemProperty("ro.product.locale.region")

        val hasXiaomiStore = isPackageInstalled(context, PKG_XIAOMI_MARKET)
        val hasVivoStore = isPackageInstalled(context, PKG_VIVO_APPSTORE)
        val hasOppoStore = isPackageInstalled(context, PKG_OPPO_MARKET)
        val hasHonorStore = isPackageInstalled(context, PKG_HONOR_MARKET)
        val hasGms = isPackageInstalled(context, PKG_GMS)

        val isChinaRegionProp = miuiRegion.equals("CN", ignoreCase = true) ||
            cscCountry.equals("CN", ignoreCase = true) ||
            localeRegion.equals("CN", ignoreCase = true)

        val isXiaomiFamily = manufacturer.contains("xiaomi") ||
            brand.contains("xiaomi") ||
            brand.contains("redmi") ||
            brand.contains("poco") ||
            miuiVersion.isNotBlank()

        val isVivoFamily = manufacturer.contains("vivo") ||
            brand.contains("vivo") ||
            brand.contains("iqoo") ||
            vivoOsVersion.isNotBlank()

        val isOppoFamily = manufacturer.contains("oppo") ||
            manufacturer.contains("oneplus") ||
            manufacturer.contains("realme") ||
            brand.contains("oppo") ||
            brand.contains("oneplus") ||
            brand.contains("realme") ||
            oplusRomVersion.isNotBlank()

        val isHonorFamily = manufacturer.contains("honor") ||
            brand.contains("honor") ||
            magicOsVersion.isNotBlank()

        val isGlobalModDevice = modDevice.contains("_global", ignoreCase = true)

        val profile: RomProfile = when {
            hasXiaomiStore || (isXiaomiFamily && !isGlobalModDevice && (isChinaRegionProp || modDevice.isNotBlank())) -> {
                RomProfile.XIAOMI_HYPEROS_CN
            }
            hasVivoStore || (isVivoFamily && (isChinaRegionProp || vivoOsVersion.contains("Origin", ignoreCase = true))) -> {
                RomProfile.VIVO_ORIGINOS_CN
            }
            hasOppoStore || (isOppoFamily && isChinaRegionProp) -> {
                RomProfile.OPPO_COLOROS_CN
            }
            hasHonorStore || (isHonorFamily && isChinaRegionProp) -> {
                RomProfile.HONOR_MAGICOS_CN
            }
            else -> RomProfile.GLOBAL_ANDROID
        }

        val type = if (profile.isChinaRom) RomType.CHINA else RomType.GLOBAL

        val detail = when (profile) {
            RomProfile.XIAOMI_HYPEROS_CN -> {
                if (modDevice.isNotBlank()) "HyperOS CN ($modDevice)" else "Xiaomi HyperOS China ROM"
            }
            RomProfile.VIVO_ORIGINOS_CN -> {
                if (vivoOsVersion.isNotBlank()) "OriginOS CN ($vivoOsVersion)" else "Vivo / iQOO OriginOS China ROM"
            }
            RomProfile.OPPO_COLOROS_CN -> {
                if (oplusRomVersion.isNotBlank()) "ColorOS CN ($oplusRomVersion)" else "Oppo / OnePlus / Realme ColorOS China ROM"
            }
            RomProfile.HONOR_MAGICOS_CN -> {
                if (magicOsVersion.isNotBlank()) "MagicOS CN ($magicOsVersion)" else "Honor MagicOS China ROM"
            }
            RomProfile.GLOBAL_ANDROID -> {
                if (modDevice.isNotBlank()) "Global ($modDevice)" else "Global Android ROM"
            }
        }

        return RomInfo(
            type = type,
            profile = profile,
            label = profile.badgeLabel,
            detail = detail,
            hasGms = hasGms
        )
    }

    fun isPackageInstalled(context: Context, packageName: String): Boolean {
        return try {
            context.packageManager.getPackageInfo(packageName, 0)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun getSystemProperty(key: String): String {
        return try {
            val clazz = Class.forName("android.os.SystemProperties")
            val getMethod = clazz.getMethod("get", String::class.java, String::class.java)
            (getMethod.invoke(null, key, "") as? String)?.trim().orEmpty()
        } catch (_: Exception) {
            ""
        }
    }
}
