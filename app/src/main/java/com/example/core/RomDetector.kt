package com.example.core

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build

enum class RomType(val badgeLabel: String) {
    CHINA("CN"),
    GLOBAL("GLOBAL")
}

data class RomInfo(
    val type: RomType,
    val regionProp: String,
    val modDeviceProp: String,
    val miuiVersionProp: String
)

/**
 * Detects whether the device is running a Xiaomi China ROM (CN) or Global/standard Android ROM
 * using read-only system properties and China/Global MIUI package signatures.
 */
object RomDetector {

    private const val PKG_XIAOMI_CN_MARKET = "com.xiaomi.market"
    private const val PKG_MIUI_MSA_GLOBAL = "com.miui.msa.global"

    fun detect(context: Context): RomInfo {
        val region = getSystemProperty("ro.miui.region").trim()
        val modDevice = getSystemProperty("ro.product.mod_device").trim()
        val miuiVersion = getSystemProperty("ro.miui.ui.version.name").trim()

        val hasChinaMarket = isPackageInstalled(context, PKG_XIAOMI_CN_MARKET)
        val hasGlobalMsa = isPackageInstalled(context, PKG_MIUI_MSA_GLOBAL)

        val romType = when {
            region.equals("CN", ignoreCase = true) -> RomType.CHINA
            modDevice.contains("global", ignoreCase = true) -> RomType.GLOBAL
            hasGlobalMsa -> RomType.GLOBAL
            hasChinaMarket && miuiVersion.isNotEmpty() -> RomType.CHINA
            else -> RomType.GLOBAL
        }

        return RomInfo(
            type = romType,
            regionProp = region,
            modDeviceProp = modDevice,
            miuiVersionProp = miuiVersion
        )
    }

    @SuppressLint("PrivateApi")
    private fun getSystemProperty(key: String): String {
        return try {
            val spClass = Class.forName("android.os.SystemProperties")
            val getMethod = spClass.getMethod("get", String::class.java, String::class.java)
            (getMethod.invoke(null, key, "") as? String).orEmpty()
        } catch (_: Throwable) {
            ""
        }
    }

    private fun isPackageInstalled(context: Context, packageName: String): Boolean {
        return try {
            val pm = context.packageManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(packageName, 0)
            }
            true
        } catch (_: Throwable) {
            false
        }
    }
}
