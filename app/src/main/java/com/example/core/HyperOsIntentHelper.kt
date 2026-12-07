package com.example.core

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings

// [DEMO 1] Multi-brand OEM deep-link helper for Xiaomi HyperOS, Vivo OriginOS, Oppo/OnePlus/Realme ColorOS, and Honor MagicOS
object HyperOsIntentHelper {

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return false
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    /**
     * Shortcut 1: Autostart / Background Launch Manager across Xiaomi, Vivo, Oppo/OnePlus/Realme, Honor
     */
    fun openAutostartSettings(context: Context): Boolean {
        val profile = RomDetector.detect(context).profile
        val candidates = buildList {
            when (profile) {
                RomProfile.XIAOMI_HYPEROS_CN -> {
                    add(
                        Intent("miui.intent.action.OP_AUTO_START").apply {
                            addCategory(Intent.CATEGORY_DEFAULT)
                        }
                    )
                    add(
                        Intent().apply {
                            component = ComponentName(
                                "com.miui.securitycenter",
                                "com.miui.permcenter.autostart.AutoStartManagementActivity"
                            )
                        }
                    )
                }
                RomProfile.VIVO_ORIGINOS_CN -> {
                    add(
                        Intent().apply {
                            component = ComponentName(
                                "com.iqoo.secure",
                                "com.iqoo.secure.ui.phoneoptimize.BgStartUpManager"
                            )
                        }
                    )
                    add(
                        Intent().apply {
                            component = ComponentName(
                                "com.vivo.permissionmanager",
                                "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"
                            )
                        }
                    )
                    add(
                        Intent().apply {
                            component = ComponentName(
                                "com.iqoo.secure",
                                "com.iqoo.secure.ui.phoneoptimize.AddWhiteListActivity"
                            )
                        }
                    )
                }
                RomProfile.OPPO_COLOROS_CN -> {
                    add(
                        Intent().apply {
                            component = ComponentName(
                                "com.coloros.safecenter",
                                "com.coloros.safecenter.permission.startup.StartupAppListActivity"
                            )
                        }
                    )
                    add(
                        Intent().apply {
                            component = ComponentName(
                                "com.oplus.safecenter",
                                "com.oplus.safecenter.permission.startup.StartupAppListActivity"
                            )
                        }
                    )
                    add(
                        Intent().apply {
                            component = ComponentName(
                                "com.oppo.safe",
                                "com.oppo.safe.permission.startup.StartupAppListActivity"
                            )
                        }
                    )
                }
                RomProfile.HONOR_MAGICOS_CN -> {
                    add(
                        Intent().apply {
                            component = ComponentName(
                                "com.hihonor.systemmanager",
                                "com.hihonor.systemmanager.optimize.process.ProtectActivity"
                            )
                        }
                    )
                    add(
                        Intent().apply {
                            component = ComponentName(
                                "com.huawei.systemmanager",
                                "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"
                            )
                        }
                    )
                }
                RomProfile.GLOBAL_ANDROID -> Unit
            }

            // Cross-brand fallback candidates in case of Global OEM ROM
            add(
                Intent("miui.intent.action.OP_AUTO_START").apply {
                    addCategory(Intent.CATEGORY_DEFAULT)
                }
            )
            add(
                Intent().apply {
                    component = ComponentName(
                        "com.miui.securitycenter",
                        "com.miui.permcenter.autostart.AutoStartManagementActivity"
                    )
                }
            )
            add(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", context.packageName, null)
                }
            )
            add(Intent(Settings.ACTION_SETTINGS))
        }
        return launchFirstResolvable(context, candidates)
    }

    /**
     * Shortcut 2: Battery / Power Optimization across Xiaomi, Vivo, Oppo/OnePlus/Realme, Honor
     */
    fun openBatteryNoRestrictions(context: Context): Boolean {
        val profile = RomDetector.detect(context).profile
        val candidates = buildList {
            when (profile) {
                RomProfile.XIAOMI_HYPEROS_CN -> {
                    add(
                        Intent("miui.intent.action.POWER_HIDE_MODE_APP_LIST").apply {
                            addCategory(Intent.CATEGORY_DEFAULT)
                        }
                    )
                    add(
                        Intent().apply {
                            component = ComponentName(
                                "com.miui.powerkeeper",
                                "com.miui.powerkeeper.ui.HiddenAppsConfigActivity"
                            )
                            putExtra("package_name", context.packageName)
                            putExtra("package_label", "HyperPush")
                        }
                    )
                }
                RomProfile.VIVO_ORIGINOS_CN -> {
                    add(
                        Intent().apply {
                            component = ComponentName(
                                "com.vivo.abe",
                                "com.vivo.applicationbehaviorengine.ui.ExcessivePowerManagerActivity"
                            )
                        }
                    )
                    add(
                        Intent().apply {
                            component = ComponentName(
                                "com.iqoo.powersaving",
                                "com.iqoo.powersaving.PowerSavingManagerActivity"
                            )
                        }
                    )
                }
                RomProfile.OPPO_COLOROS_CN -> {
                    add(
                        Intent().apply {
                            component = ComponentName(
                                "com.coloros.oppoguardelf",
                                "com.coloros.powermanager.fuelgaue.PowerUsageModelActivity"
                            )
                        }
                    )
                    add(
                        Intent().apply {
                            component = ComponentName(
                                "com.oplus.battery",
                                "com.oplus.powermanager.fuelgaue.PowerUsageModelActivity"
                            )
                        }
                    )
                }
                RomProfile.HONOR_MAGICOS_CN -> {
                    add(
                        Intent().apply {
                            component = ComponentName(
                                "com.hihonor.systemmanager",
                                "com.hihonor.systemmanager.power.ui.HwPowerManagerActivity"
                            )
                        }
                    )
                    add(
                        Intent().apply {
                            component = ComponentName(
                                "com.huawei.systemmanager",
                                "com.huawei.systemmanager.power.ui.HwPowerManagerActivity"
                            )
                        }
                    )
                }
                RomProfile.GLOBAL_ANDROID -> Unit
            }

            add(
                Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                    data = Uri.parse("package:${context.packageName}")
                }
            )
            add(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            add(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", context.packageName, null)
                }
            )
            add(Intent(Settings.ACTION_SETTINGS))
        }
        return launchFirstResolvable(context, candidates)
    }

    /**
     * Opens OEM Sleep Standby / Power Center Settings with safe fallbacks.
     */
    fun openSleepStandbySettings(context: Context): Boolean {
        val candidates = listOf(
            Intent().apply {
                component = ComponentName(
                    "com.miui.securitycenter",
                    "com.miui.powercenter.PowerSettings"
                )
            },
            Intent().apply {
                component = ComponentName(
                    "com.miui.powerkeeper",
                    "com.miui.powerkeeper.ui.PowerKeeperConfigureActivity"
                )
            },
            Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS),
            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
            Intent(Settings.ACTION_SETTINGS)
        )
        return launchFirstResolvable(context, candidates)
    }

    /**
     * Shortcut 3: Notifications / Notification History Settings with safe fallbacks.
     */
    fun openNotificationHistory(context: Context): Boolean {
        val candidates = listOf(
            Intent("android.settings.NOTIFICATION_HISTORY"),
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            },
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
            },
            Intent(Settings.ACTION_SETTINGS)
        )
        return launchFirstResolvable(context, candidates)
    }

    /**
     * Shortcut 4: App Management / Default Apps Settings across all OEM ROMs.
     */
    fun openDefaultAppsSettings(context: Context): Boolean {
        val candidates = listOf(
            Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS),
            Intent(Settings.ACTION_APPLICATION_SETTINGS),
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
            },
            Intent(Settings.ACTION_SETTINGS)
        )
        return launchFirstResolvable(context, candidates)
    }

    /**
     * Opens OEM App Permissions / App Details page for a target package (e.g. WhatsApp, Telegram)
     * with safe fallback to standard Android App Info.
     */
    fun openMiuiOtherPermissions(context: Context, targetPackage: String): Boolean {
        val profile = RomDetector.detect(context).profile
        val candidates = buildList {
            if (profile == RomProfile.XIAOMI_HYPEROS_CN) {
                add(
                    Intent("miui.intent.action.APP_PERM_EDITOR").apply {
                        setClassName(
                            "com.miui.securitycenter",
                            "com.miui.permcenter.permissions.PermissionsEditorActivity"
                        )
                        putExtra("extra_pkgname", targetPackage)
                    }
                )
                add(
                    Intent("miui.intent.action.APP_PERM_EDITOR").apply {
                        putExtra("extra_pkgname", targetPackage)
                    }
                )
            }
            if (Build.VERSION.SDK_INT >= 34) {
                add(
                    Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
                        data = Uri.fromParts("package", targetPackage, null)
                    }
                )
            }
            add(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", targetPackage, null)
                }
            )
            add(Intent(Settings.ACTION_SETTINGS))
        }
        return launchFirstResolvable(context, candidates)
    }

    fun openNotificationListenerSettings(context: Context): Boolean {
        val candidates = listOf(
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS),
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
            },
            Intent(Settings.ACTION_SETTINGS)
        )
        return launchFirstResolvable(context, candidates)
    }

    private fun launchFirstResolvable(context: Context, intents: List<Intent>): Boolean {
        for (intent in intents) {
            try {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                return true
            } catch (_: Exception) {
                // Continue to fallback intent
            }
        }
        return false
    }
}
