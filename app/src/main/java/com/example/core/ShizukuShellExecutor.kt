package com.example.core

import android.content.ContentResolver
import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.ContactsContract
import com.example.data.AppTargetKey
import com.example.data.CnDebloaterRepository
import com.example.data.EngineCommandLog
import com.example.data.HyperPushPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import rikka.shizuku.Shizuku
import java.lang.reflect.Method
import java.net.InetSocketAddress
import java.net.Socket

data class ShellResult(
    val success: Boolean,
    val exitCode: Int,
    val output: String,
    val error: String
)

data class BatchApplyResult(
    val allSucceeded: Boolean,
    val summary: String,
    val dozeStatus: String
)

data class PushDiagnosticResult(
    val gmsInstalled: Boolean = false,
    val gsfInstalled: Boolean = false,
    val port5228Reachable: Boolean = false,
    val fcmLatencyMs: Long? = null,
    val fcmPort: Int = PushLatencyProber.DEFAULT_PORT,
    val dozeDisabled: Boolean = false,
    val dozeLabel: String = "UNK"
)

data class CallWakeResult(
    val fullScreenGranted: Boolean,
    val miuiLockScreenGranted: Boolean
)

data class CallWakeBatchResult(
    val perAppResults: Map<String, CallWakeResult>,
    val allMiuiLockScreenGranted: Boolean
)

object ShizukuShellExecutor {

    // HARD ANTI-BOOTLOOP GUARDRAIL: NEVER allow disabling, suspending, or uninstalling these packages
    val BOOTLOOP_PROTECTED_PACKAGES: Set<String> = setOf(
        "com.miui.securitycenter",
        "com.xiaomi.finddevice",
        "com.android.systemui",
        "com.miui.home",
        "com.xiaomi.account",
        "com.miui.miwallpaper",
        "com.xiaomi.xmsf",
        "com.google.android.gms",
        "com.google.android.gsf"
    )

    private val GOOGLE_PUSH_PACKAGES = listOf(
        "com.google.android.gms",
        "com.google.android.gsf",
        "com.android.vending"
    )
    private val DUAL_GMS_PACKAGES = listOf(
        "com.google.android.gms",
        "com.google.android.gsf"
    )
    val DEFAULT_DOWNLOAD_BROWSER_PACKAGES = setOf(
        "com.android.chrome",
        "com.brave.browser",
        "com.microsoft.emmx",
        "org.mozilla.firefox",
        "com.opera.browser",
        "com.vivaldi.browser",
        "com.kiwibrowser.browser",
        "com.sec.android.app.sbrowser",
        "com.dv.adm",
        "com.dv.get",
        "idm.internet.download.manager",
        "idm.internet.download.manager.plus",
        "org.freedownloadmanager.fdm"
    )
    val DEFAULT_CLOUD_BACKUP_PACKAGES = setOf(
        "com.google.android.apps.photos",
        "com.google.android.apps.docs",
        "com.microsoft.skydrive",
        "com.dropbox.android",
        "mega.privacy.android.app",
        "com.terabox.client"
    )
    val DEFAULT_CALL_WAKE_PACKAGES = setOf(
        "com.whatsapp",
        "com.whatsapp.w4b",
        "org.telegram.messenger",
        "org.telegram.messenger.web",
        "org.thunderdog.challegram",
        "com.facebook.orca",
        "com.viber.voip",
        "org.thoughtcrime.securesms",
        "com.discord",
        "com.imo.android.imoim",
        "com.google.android.apps.tachyon",
        "com.google.android.deskclock",
        "com.android.deskclock",
        "com.miui.deskclock"
    )
    private val SYSTEM_CONTACTS_PACKAGES = listOf(
        "com.google.android.syncadapters.contacts",
        "com.google.android.syncadapters.calendar",
        "com.android.providers.contacts"
    )
    val DEFAULT_CONTACTS_USER_PACKAGES = setOf(
        "com.google.android.contacts",
        "com.google.android.calendar",
        "com.google.android.dialer",
        "com.android.contacts",
        "com.miui.contacts",
        "com.whatsapp",
        "com.whatsapp.w4b",
        "org.telegram.messenger",
        "com.viber.voip",
        "org.thoughtcrime.securesms",
        "com.imo.android.imoim"
    )
    val SAFE_AD_PACKAGES = listOf(
        "com.miui.analytics",
        "com.miui.systemAdSolution"
    )

    private const val POWERKEEPER_PACKAGE = "com.miui.powerkeeper"
    private const val COMMAND_TIMEOUT_MS = 10_000L
    private const val USER_DUAL_APPS = AppTargetKey.USER_DUAL
    private val VALID_PACKAGE_REGEX = Regex("^[a-zA-Z0-9._]+$")
    private val USER_999_REGEX = Regex("\\b999\\b")

    fun isPackageInstalled(context: Context, pkg: String): Boolean {
        return try {
            context.packageManager.getApplicationInfo(pkg, 0)
            true
        } catch (_: Throwable) {
            false
        }
    }

    fun isPackageInstalledAndEnabled(context: Context, pkg: String): Boolean {
        return try {
            context.packageManager.getApplicationInfo(pkg, 0).enabled
        } catch (_: Throwable) {
            false
        }
    }

    private fun resolvePackageUid(context: Context, pkg: String): Int? {
        return try {
            context.packageManager.getApplicationInfo(pkg, 0).uid
        } catch (_: Throwable) {
            null
        }
    }

    private fun computeDualUid(baseUid: Int): Int =
        USER_DUAL_APPS * 100_000 + (baseUid % 100_000)

    suspend fun listDualAppPackages(): List<String> = withContext(Dispatchers.IO) {
        if (!isShizukuReady()) return@withContext emptyList()
        val result = exec(
            command = "pm list packages --user $USER_DUAL_APPS -3",
            preferences = null,
            recordLog = false
        )
        if (!result.success || result.output.isBlank()) {
            return@withContext emptyList()
        }
        result.output
            .lineSequence()
            .map { it.trim().removePrefix("package:").trim() }
            .filter { it.isNotEmpty() && VALID_PACKAGE_REGEX.matches(it) }
            .distinct()
            .toList()
    }

    suspend fun hasDualAppsUser(): Boolean = withContext(Dispatchers.IO) {
        if (!isShizukuReady()) return@withContext false
        val result = exec("pm list users", preferences = null, recordLog = false)
        result.success && USER_999_REGEX.containsMatchIn(result.output)
    }

    suspend fun checkFcmSocketReachable(
        preferences: HyperPushPreferences? = null
    ): Boolean = withContext(Dispatchers.IO) {
        val probe = PushLatencyProber.probeMtalk5228()
        preferences?.setLastFcmLatencyMs(probe.latencyMs)
        preferences?.setLastFcmPort(probe.port)
        preferences?.recordTelemetryCycle(success = probe.reachable, nowMs = probe.timestampMs)
        probe.reachable
    }

    private val newProcessMethod: Method? by lazy {
        runCatching {
            Shizuku::class.java.getDeclaredMethod(
                "newProcess",
                Array<String>::class.java,
                Array<String>::class.java,
                String::class.java
            ).apply {
                isAccessible = true
            }
        }.getOrNull()
    }

    fun isShizukuReady(): Boolean {
        return try {
            Shizuku.pingBinder() &&
                !Shizuku.isPreV11() &&
                Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        } catch (_: Throwable) {
            false
        }
    }

    suspend fun exec(
        command: String,
        preferences: HyperPushPreferences? = null,
        recordLog: Boolean = true
    ): ShellResult = withContext(Dispatchers.IO) {
        if (!isShizukuReady()) {
            val result = ShellResult(
                success = false,
                exitCode = -1,
                output = "",
                error = "Shizuku service not linked or permission denied"
            )
            if (recordLog) {
                preferences?.appendCommandLog(
                    EngineCommandLog(
                        timestampMs = System.currentTimeMillis(),
                        command = command,
                        success = false,
                        detail = result.error
                    )
                )
            }
            return@withContext result
        }

        val method = newProcessMethod
        if (method == null) {
            val result = ShellResult(
                success = false,
                exitCode = -2,
                output = "",
                error = "Shizuku.newProcess unavailable"
            )
            if (recordLog) {
                preferences?.appendCommandLog(
                    EngineCommandLog(
                        timestampMs = System.currentTimeMillis(),
                        command = command,
                        success = false,
                        detail = result.error
                    )
                )
            }
            return@withContext result
        }

        var process: Process? = null
        val result = try {
            process = method.invoke(
                null,
                arrayOf("sh", "-c", command),
                null,
                null
            ) as? Process

            if (process == null) {
                ShellResult(
                    success = false,
                    exitCode = -3,
                    output = "",
                    error = "Failed to spawn Shizuku shell process"
                )
            } else {
                try {
                    process.outputStream.close()
                } catch (_: Throwable) {
                    // Ignore if stream is already closed
                }

                val activeProcess = process
                withTimeoutOrNull(COMMAND_TIMEOUT_MS) {
                    coroutineContext[Job]?.invokeOnCompletion { cause ->
                        if (cause != null) {
                            runCatching { activeProcess.destroy() }
                        }
                    }
                    coroutineScope {
                        val stdoutDeferred = async(Dispatchers.IO) {
                            runCatching {
                                activeProcess.inputStream.bufferedReader().use { it.readText() }
                            }.getOrDefault("")
                        }
                        val stderrDeferred = async(Dispatchers.IO) {
                            runCatching {
                                activeProcess.errorStream.bufferedReader().use { it.readText() }
                            }.getOrDefault("")
                        }

                        val exitCode = runInterruptible(Dispatchers.IO) {
                            activeProcess.waitFor()
                        }
                        val output = stdoutDeferred.await().trim()
                        val error = stderrDeferred.await().trim()

                        ShellResult(
                            success = exitCode == 0,
                            exitCode = exitCode,
                            output = output,
                            error = error
                        )
                    }
                } ?: ShellResult(
                    success = false,
                    exitCode = -4,
                    output = "",
                    error = "Command timed out"
                )
            }
        } catch (t: Throwable) {
            val msg = t.cause?.message ?: t.message ?: "Shizuku invocation failed"
            ShellResult(
                success = false,
                exitCode = -1,
                output = "",
                error = msg
            )
        } finally {
            runCatching { process?.destroy() }
        }

        if (recordLog) {
            preferences?.appendCommandLog(
                EngineCommandLog(
                    timestampMs = System.currentTimeMillis(),
                    command = command,
                    success = result.success,
                    detail = if (result.success) result.output else result.error
                )
            )
        }
        result
    }

    suspend fun removeBloatPackage(
        pkg: String,
        preferences: HyperPushPreferences? = null
    ): ShellResult = withContext(Dispatchers.IO) {
        if (!VALID_PACKAGE_REGEX.matches(pkg) ||
            pkg in BOOTLOOP_PROTECTED_PACKAGES ||
            pkg !in CnDebloaterRepository.SAFE_DEBLOAT_ALLOWLIST
        ) {
            return@withContext ShellResult(
                success = false,
                exitCode = -1,
                output = "",
                error = "Blocked by anti-bootloop guardrail"
            )
        }

        val candidates = listOf(
            "pm uninstall -k --user 0 $pkg",
            "pm disable-user --user 0 $pkg",
            "pm suspend --user 0 $pkg"
        )
        if (!isShizukuReady()) {
            return@withContext exec(candidates.first(), preferences, recordLog = true)
        }

        var lastCmd = candidates.first()
        var lastRes = ShellResult(false, -1, "", "Failed to remove $pkg")
        for (cmd in candidates) {
            val res = exec(cmd, preferences, recordLog = false)
            lastCmd = cmd
            lastRes = res
            if (res.success) {
                preferences?.appendCommandLog(
                    EngineCommandLog(
                        timestampMs = System.currentTimeMillis(),
                        command = cmd,
                        success = true,
                        detail = res.output
                    )
                )
                return@withContext res
            }
        }

        preferences?.appendCommandLog(
            EngineCommandLog(
                timestampMs = System.currentTimeMillis(),
                command = lastCmd,
                success = false,
                detail = lastRes.error
            )
        )
        lastRes
    }

    suspend fun restoreBloatPackage(
        pkg: String,
        preferences: HyperPushPreferences? = null
    ): ShellResult = withContext(Dispatchers.IO) {
        if (!VALID_PACKAGE_REGEX.matches(pkg) || pkg !in CnDebloaterRepository.SAFE_DEBLOAT_ALLOWLIST) {
            return@withContext ShellResult(
                success = false,
                exitCode = -1,
                output = "",
                error = "Package not in debloater catalog"
            )
        }

        val commands = listOf(
            "cmd package install-existing $pkg",
            "pm unsuspend --user 0 $pkg",
            "pm enable $pkg"
        )
        if (!isShizukuReady()) {
            return@withContext exec(commands.first(), preferences, recordLog = true)
        }

        val results = commands.map { cmd -> exec(cmd, preferences, recordLog = false) }
        val best = results.lastOrNull { it.success } ?: results.last()
        preferences?.appendCommandLog(
            EngineCommandLog(
                timestampMs = System.currentTimeMillis(),
                command = "restore-package $pkg",
                success = best.success,
                detail = if (best.success) "Restored" else best.error
            )
        )
        best
    }

    suspend fun disablePowerKeeper(preferences: HyperPushPreferences? = null): ShellResult {
        val commands = listOf(
            "pm disable-user --user 0 $POWERKEEPER_PACKAGE",
            "pm uninstall -k --user 0 $POWERKEEPER_PACKAGE",
            "pm suspend --user 0 $POWERKEEPER_PACKAGE"
        )
        if (!isShizukuReady()) {
            return exec(commands.first(), preferences, recordLog = true)
        }

        var lastCommand = commands.last()
        var lastResult = ShellResult(
            success = false,
            exitCode = -1,
            output = "",
            error = "Failed to disable PowerKeeper"
        )
        for (command in commands) {
            val result = exec(command, preferences, recordLog = false)
            lastCommand = command
            lastResult = result
            if (result.success) {
                preferences?.appendCommandLog(
                    EngineCommandLog(
                        timestampMs = System.currentTimeMillis(),
                        command = command,
                        success = true,
                        detail = result.output
                    )
                )
                preferences?.setPowerKeeperDisabled(true)
                return result
            }
        }

        preferences?.appendCommandLog(
            EngineCommandLog(
                timestampMs = System.currentTimeMillis(),
                command = lastCommand,
                success = false,
                detail = lastResult.error
            )
        )
        return lastResult
    }

    suspend fun enablePowerKeeper(preferences: HyperPushPreferences? = null): ShellResult {
        val commands = listOf(
            "cmd package install-existing $POWERKEEPER_PACKAGE",
            "pm unsuspend --user 0 $POWERKEEPER_PACKAGE",
            "pm enable $POWERKEEPER_PACKAGE"
        )
        val results = commands.map { cmd ->
            exec(cmd, preferences, recordLog = true)
        }
        val anySucceeded = results.any { it.success }
        if (anySucceeded) {
            preferences?.setPowerKeeperDisabled(false)
            return results.lastOrNull { it.success } ?: results.last()
        }
        return results.last()
    }

    suspend fun isPowerKeeperDisabled(preferences: HyperPushPreferences? = null): Boolean {
        val enabledResult = exec("pm list packages -e", preferences, recordLog = false)
        val disabledResult = exec("pm list packages -d", preferences, recordLog = false)

        val inDisabledList = disabledResult.success &&
            disabledResult.output.containsPackage(POWERKEEPER_PACKAGE)
        val missingFromEnabledList = enabledResult.success &&
            enabledResult.output.isNotBlank() &&
            !enabledResult.output.containsPackage(POWERKEEPER_PACKAGE)

        if (inDisabledList || missingFromEnabledList) {
            preferences?.setPowerKeeperDisabled(true)
            return true
        }

        val dumpsysResult = exec(
            "dumpsys package $POWERKEEPER_PACKAGE",
            preferences,
            recordLog = false
        )

        if (!enabledResult.success && !disabledResult.success && !dumpsysResult.success) {
            return preferences?.isPowerKeeperDisabled() ?: false
        }

        val isSuspended = dumpsysResult.success &&
            dumpsysResult.output.contains("suspended=true", ignoreCase = true)

        preferences?.setPowerKeeperDisabled(isSuspended)
        return isSuspended
    }

    private fun String.containsPackage(pkg: String): Boolean {
        return lineSequence().any { raw ->
            val trimmed = raw.trim()
            trimmed == "package:$pkg" || trimmed == pkg
        }
    }

    suspend fun enforceKernelFreezerDefault(preferences: HyperPushPreferences? = null) {
        if (!isShizukuReady()) return
        exec("settings put global cached_apps_freezer default", preferences, recordLog = false)
        exec("device_config delete activity_manager_native_boot use_freezer", preferences, recordLog = false)
    }

    suspend fun disableDoze(preferences: HyperPushPreferences? = null): ShellResult {
        val dozeMode = preferences?.getDozeModeType() ?: HyperPushPreferences.DOZE_MODE_DEEP_ONLY
        val dozeCommand = if (dozeMode == HyperPushPreferences.DOZE_MODE_ALL) {
            "dumpsys deviceidle disable all"
        } else {
            "dumpsys deviceidle disable deep"
        }

        if (!isShizukuReady()) {
            return exec(dozeCommand, preferences)
        }

        val dozeRes = exec(dozeCommand, preferences)
        // Zero-Lag Battery Architecture: ALWAYS keep global Android Kernel App Freezer ON (default)
        enforceKernelFreezerDefault(preferences)
        if (dozeRes.success) {
            val statusLabel = if (dozeMode == HyperPushPreferences.DOZE_MODE_ALL) {
                "ALL OFF"
            } else {
                "DEEP OFF"
            }
            preferences?.setDozeStatusLabel(statusLabel)
        }
        return dozeRes
    }

    suspend fun enableDoze(preferences: HyperPushPreferences? = null): ShellResult {
        if (!isShizukuReady()) {
            return exec("dumpsys deviceidle enable all", preferences)
        }
        val dozeRes = exec("dumpsys deviceidle enable all", preferences)
        enforceKernelFreezerDefault(preferences)
        if (dozeRes.success) {
            preferences?.setDozeStatusLabel("ON")
        }
        return dozeRes
    }

    suspend fun restoreAppFreezer(preferences: HyperPushPreferences? = null): ShellResult {
        if (!isShizukuReady()) {
            return exec("settings put global cached_apps_freezer default", preferences)
        }
        val res = exec("settings put global cached_apps_freezer default", preferences)
        exec("device_config delete activity_manager_native_boot use_freezer", preferences, recordLog = false)
        return res
    }

    suspend fun checkDozeStatus(
        preferences: HyperPushPreferences? = null,
        recordLog: Boolean = true
    ): String {
        val result = exec("dumpsys deviceidle enabled", preferences, recordLog = recordLog)
        val parsed = if (!result.success) {
            "Unknown"
        } else {
            val normalized = result.output.lowercase().trim()
            val lines = normalized.lines().map { it.trim() }.filter { it.isNotEmpty() }
            val configuredDeepOnly =
                (preferences?.getDozeModeType() ?: HyperPushPreferences.DOZE_MODE_DEEP_ONLY) ==
                    HyperPushPreferences.DOZE_MODE_DEEP_ONLY
            when {
                lines.size >= 2 && lines[0] == "0" && lines[1] == "0" -> "ALL OFF"
                lines.size >= 2 && lines[0] == "1" && lines[1] == "0" -> "DEEP OFF"
                lines.size >= 2 && lines[0] == "1" && lines[1] == "1" -> "ON"
                normalized == "0" ||
                    (lines.isNotEmpty() && lines.all { it == "0" }) ||
                    normalized.contains("false") ||
                    normalized.contains("disabled") -> if (configuredDeepOnly) "DEEP OFF" else "ALL OFF"
                normalized == "1" ||
                    lines.any { it == "1" } ||
                    normalized.contains("true") ||
                    normalized.contains("enabled") -> "ON"
                else -> "Unknown"
            }
        }
        preferences?.setDozeStatusLabel(parsed)
        return parsed
    }

    private fun ShellResult.isStandbyExemptSuccess(): Boolean {
        if (!success || exitCode != 0) return false
        val combined = "$output\n$error"
        return !combined.contains("Error", ignoreCase = true) &&
            !combined.contains("Exception", ignoreCase = true) &&
            !combined.contains("Unknown", ignoreCase = true) &&
            !combined.contains("Invalid", ignoreCase = true)
    }

    private suspend fun setStandbyBucketExemptOrActive(
        pkg: String,
        userId: Int,
        preferences: HyperPushPreferences?,
        recordLog: Boolean = true
    ): ShellResult {
        val exemptCmd = "am set-standby-bucket --user $userId $pkg exempted"
        val exemptRes = exec(exemptCmd, preferences, recordLog = false)
        if (exemptRes.isStandbyExemptSuccess()) {
            if (recordLog) {
                preferences?.appendCommandLog(
                    EngineCommandLog(
                        timestampMs = System.currentTimeMillis(),
                        command = exemptCmd,
                        success = true,
                        detail = exemptRes.output
                    )
                )
            }
            return exemptRes
        }
        val activeCmd = "am set-standby-bucket --user $userId $pkg active"
        return exec(activeCmd, preferences, recordLog = recordLog)
    }

    private suspend fun applyAntiRevokeAndNotifOps(
        pkg: String,
        userId: Int
    ) {
        val silentCommands = listOf(
            "cmd appops set --user $userId $pkg AUTO_REVOKE_PERMISSIONS_IF_UNUSED ignore",
            "cmd appops set --user $userId $pkg POST_NOTIFICATION allow",
            "pm grant --user $userId $pkg android.permission.POST_NOTIFICATIONS"
        )
        silentCommands.forEach { cmd ->
            exec(cmd, preferences = null, recordLog = false)
        }
    }

    suspend fun lockGms(
        context: Context,
        preferences: HyperPushPreferences? = null
    ): List<ShellResult> {
        if (!isShizukuReady()) {
            return listOf(exec("dumpsys deviceidle whitelist +com.google.android.gms", preferences))
        }

        val results = mutableListOf<ShellResult>()
        for (pkg in GOOGLE_PUSH_PACKAGES) {
            val uid = resolvePackageUid(context, pkg) ?: continue
            results.add(exec("dumpsys deviceidle whitelist +$pkg", preferences))
            results.add(
                setStandbyBucketExemptOrActive(
                    pkg = pkg,
                    userId = AppTargetKey.USER_PRIMARY,
                    preferences = preferences,
                    recordLog = true
                )
            )
            val commands = listOf(
                "am set-inactive $pkg false",
                "cmd appops set $pkg RUN_IN_BACKGROUND allow",
                "cmd appops set $pkg RUN_ANY_IN_BACKGROUND allow",
                "cmd appops set $pkg START_FOREGROUND allow",
                "cmd appops set $pkg WAKE_LOCK allow",
                "cmd netpolicy add restrict-background-whitelist $uid"
            )
            commands.forEach { cmd ->
                results.add(exec(cmd, preferences))
            }
            applyAntiRevokeAndNotifOps(pkg = pkg, userId = AppTargetKey.USER_PRIMARY)
        }

        if (hasDualAppsUser()) {
            val user999Pkgs = exec(
                command = "pm list packages --user $USER_DUAL_APPS",
                preferences = null,
                recordLog = false
            )
            for (pkg in DUAL_GMS_PACKAGES) {
                if (user999Pkgs.success &&
                    user999Pkgs.output.isNotBlank() &&
                    !user999Pkgs.output.containsPackage(pkg)
                ) {
                    continue
                }
                val baseUid = resolvePackageUid(context, pkg) ?: continue
                val dualUid = computeDualUid(baseUid)
                val bucketRes = setStandbyBucketExemptOrActive(
                    pkg = pkg,
                    userId = USER_DUAL_APPS,
                    preferences = preferences,
                    recordLog = false
                )
                if (bucketRes.success) {
                    preferences?.appendCommandLog(
                        EngineCommandLog(
                            timestampMs = System.currentTimeMillis(),
                            command = "am set-standby-bucket --user $USER_DUAL_APPS $pkg exempted",
                            success = true,
                            detail = bucketRes.output
                        )
                    )
                }
                val dualCommands = listOf(
                    "am set-inactive --user $USER_DUAL_APPS $pkg false",
                    "cmd appops set --user $USER_DUAL_APPS $pkg RUN_IN_BACKGROUND allow",
                    "cmd appops set --user $USER_DUAL_APPS $pkg RUN_ANY_IN_BACKGROUND allow",
                    "cmd appops set --user $USER_DUAL_APPS $pkg START_FOREGROUND allow",
                    "cmd appops set --user $USER_DUAL_APPS $pkg WAKE_LOCK allow",
                    "cmd netpolicy add restrict-background-whitelist $dualUid"
                )
                dualCommands.forEach { cmd ->
                    val res = exec(cmd, preferences, recordLog = false)
                    if (res.success) {
                        preferences?.appendCommandLog(
                            EngineCommandLog(
                                timestampMs = System.currentTimeMillis(),
                                command = cmd,
                                success = true,
                                detail = res.output
                            )
                        )
                    }
                }
                applyAntiRevokeAndNotifOps(pkg = pkg, userId = USER_DUAL_APPS)
            }
        }

        if (results.isEmpty()) {
            return listOf(
                ShellResult(
                    success = false,
                    exitCode = -1,
                    output = "",
                    error = "Google Push packages not installed"
                )
            )
        }
        return results
    }

    /**
     * Strictly applies Notification Delay push protection to a guarded app (Tab 2).
     */
    suspend fun protectApp(
        context: Context,
        pkg: String,
        userId: Int = AppTargetKey.USER_PRIMARY,
        preferences: HyperPushPreferences? = null
    ): List<ShellResult> {
        if (!VALID_PACKAGE_REGEX.matches(pkg)) {
            return listOf(ShellResult(false, -1, "", "Invalid package name"))
        }
        if (!isShizukuReady()) {
            return listOf(exec("dumpsys deviceidle whitelist +$pkg", preferences))
        }

        val baseUid = resolvePackageUid(context, pkg)
        val results = mutableListOf<ShellResult>()

        results.add(
            setStandbyBucketExemptOrActive(
                pkg = pkg,
                userId = userId,
                preferences = preferences,
                recordLog = true
            )
        )

        val commands = if (userId == USER_DUAL_APPS) {
            val dualUid = baseUid?.let { computeDualUid(it) }
            mutableListOf(
                "am set-inactive --user $USER_DUAL_APPS $pkg false",
                "cmd appops set --user $USER_DUAL_APPS $pkg RUN_IN_BACKGROUND allow",
                "cmd appops set --user $USER_DUAL_APPS $pkg RUN_ANY_IN_BACKGROUND allow",
                "cmd appops set --user $USER_DUAL_APPS $pkg START_FOREGROUND allow",
                "cmd appops set --user $USER_DUAL_APPS $pkg WAKE_LOCK allow"
            ).apply {
                if (dualUid != null) {
                    add("cmd netpolicy add restrict-background-whitelist $dualUid")
                }
                add("dumpsys deviceidle whitelist +$pkg")
            }
        } else {
            mutableListOf(
                "dumpsys deviceidle whitelist +$pkg",
                "am set-inactive $pkg false",
                "cmd appops set $pkg RUN_IN_BACKGROUND allow",
                "cmd appops set $pkg RUN_ANY_IN_BACKGROUND allow",
                "cmd appops set $pkg START_FOREGROUND allow",
                "cmd appops set $pkg WAKE_LOCK allow"
            ).apply {
                if (baseUid != null) {
                    add("cmd netpolicy add restrict-background-whitelist $baseUid")
                }
            }
        }

        commands.forEach { results.add(exec(it, preferences)) }

        applyAntiRevokeAndNotifOps(pkg = pkg, userId = userId)

        val miuiAutostartCmd = if (userId == USER_DUAL_APPS) {
            "cmd appops set --user $USER_DUAL_APPS $pkg 10008 allow"
        } else {
            "cmd appops set $pkg 10008 allow"
        }
        val miuiAutostartRes = exec(miuiAutostartCmd, preferences, recordLog = false)
        if (miuiAutostartRes.success) {
            preferences?.appendCommandLog(
                EngineCommandLog(
                    timestampMs = System.currentTimeMillis(),
                    command = miuiAutostartCmd,
                    success = true,
                    detail = miuiAutostartRes.output
                )
            )
        }

        return results
    }

    suspend fun unprotectApp(
        context: Context,
        pkg: String,
        userId: Int = AppTargetKey.USER_PRIMARY,
        preferences: HyperPushPreferences? = null,
        keepDeviceIdleWhitelist: Boolean = false
    ): ShellResult {
        if (!VALID_PACKAGE_REGEX.matches(pkg)) {
            return ShellResult(false, -1, "", "Invalid package name")
        }
        if (!isShizukuReady()) {
            return exec("dumpsys deviceidle whitelist -$pkg", preferences)
        }

        val baseUid = resolvePackageUid(context, pkg)
        val targetUid = if (baseUid != null) {
            if (userId == USER_DUAL_APPS) computeDualUid(baseUid) else baseUid
        } else {
            null
        }

        val whitelistRes = if (!keepDeviceIdleWhitelist) {
            exec("dumpsys deviceidle whitelist -$pkg", preferences)
        } else {
            null
        }
        val netPolicyRes = if (targetUid != null) {
            exec("cmd netpolicy remove restrict-background-whitelist $targetUid", preferences)
        } else {
            null
        }

        return when {
            whitelistRes != null && !whitelistRes.success -> whitelistRes
            netPolicyRes != null && !netPolicyRes.success -> netPolicyRes
            else -> whitelistRes ?: netPolicyRes ?: ShellResult(true, 0, "", "")
        }
    }

    /**
     * Download Guard: applies to auto-detected installed browsers and download managers.
     */
    suspend fun applyDownloadGuard(
        context: Context,
        enabled: Boolean,
        selectedAppKeys: Set<String>,
        preferences: HyperPushPreferences? = null
    ): List<ShellResult> = withContext(Dispatchers.IO) {
        val targetKeys = LinkedHashSet<String>()
        selectedAppKeys.forEach { targetKeys.add(AppTargetKey.normalize(it)) }

        if (!isShizukuReady() || targetKeys.isEmpty()) {
            return@withContext emptyList()
        }

        val results = mutableListOf<ShellResult>()
        val protectedSet = preferences?.getProtectedPackages().orEmpty()
        for (rawKey in targetKeys) {
            val (userId, pkg) = AppTargetKey.parse(rawKey)
            if (!VALID_PACKAGE_REGEX.matches(pkg)) continue
            val baseUid = resolvePackageUid(context, pkg)
            val targetUid = baseUid?.let { if (userId == USER_DUAL_APPS) computeDualUid(it) else it }

            if (enabled) {
                val bucketRes = setStandbyBucketExemptOrActive(
                    pkg = pkg,
                    userId = userId,
                    preferences = preferences,
                    recordLog = false
                )
                if (bucketRes.success) results.add(bucketRes)

                val userPrefix = if (userId == USER_DUAL_APPS) "--user $USER_DUAL_APPS " else ""
                val commands = mutableListOf(
                    "dumpsys deviceidle whitelist +$pkg",
                    "am set-inactive ${userPrefix}$pkg false",
                    "cmd appops set ${userPrefix}$pkg RUN_IN_BACKGROUND allow",
                    "cmd appops set ${userPrefix}$pkg RUN_ANY_IN_BACKGROUND allow",
                    "cmd appops set ${userPrefix}$pkg START_FOREGROUND allow",
                    "cmd appops set ${userPrefix}$pkg WAKE_LOCK allow",
                    "cmd appops set --user $userId $pkg AUTO_REVOKE_PERMISSIONS_IF_UNUSED ignore"
                )
                if (targetUid != null) {
                    commands.add("cmd netpolicy add restrict-background-whitelist $targetUid")
                }
                commands.forEach { cmd ->
                    val res = exec(cmd, preferences, recordLog = false)
                    if (res.success) results.add(res)
                }
            } else {
                if (rawKey !in protectedSet) {
                    results.add(exec("dumpsys deviceidle whitelist -$pkg", preferences, recordLog = false))
                    if (targetUid != null) {
                        results.add(exec("cmd netpolicy remove restrict-background-whitelist $targetUid", preferences, recordLog = false))
                    }
                }
            }
        }
        preferences?.appendCommandLog(
            EngineCommandLog(
                timestampMs = System.currentTimeMillis(),
                command = "download-guard ${if (enabled) "--lock" else "--clear"} (${targetKeys.size})",
                success = true,
                detail = if (enabled) "Applied to ${targetKeys.size} targets" else "Cleared"
            )
        )
        results
    }

    private fun ShellResult.isAppOpCleanSuccess(): Boolean {
        if (!success || exitCode != 0) return false
        val combined = "$output\n$error"
        return !combined.contains("Unknown operation", ignoreCase = true) &&
            !combined.contains("SecurityException", ignoreCase = true)
    }

    private suspend fun resolvePackageUidViaShell(pkg: String, userId: Int): Int? {
        val res = exec(
            command = "pm list packages -U --user $userId $pkg",
            preferences = null,
            recordLog = false
        )
        if (!res.success || res.output.isBlank()) return null
        val targetPrefix = "package:$pkg "
        val matchingLine = res.output.lineSequence()
            .map { it.trim() }
            .firstOrNull { it.startsWith(targetPrefix) && it.contains("uid:") }
            ?: return null
        return matchingLine.substringAfter("uid:")
            .takeWhile { it.isDigit() }
            .toIntOrNull()
    }

    /**
     * Permanent overnight Incoming Call Wake protection:
     * 1. Auto anti-freeze + standby exemption (exempted -> active fallback, deviceidle whitelist,
     *    RUN_IN_BACKGROUND, RUN_ANY_IN_BACKGROUND) so HyperOS millet freezer never kills the app overnight.
     * 2. Enforces all Android 14/15 UID-level & MIUI lock-screen full-screen wake flags
     *    (USE_FULL_SCREEN_INTENT per-user & per-UID, netpolicy whitelist, POST_NOTIFICATION,
     *    WAKE_LOCK, START_FOREGROUND, SYSTEM_ALERT_WINDOW, 10020, 10021, TURN_SCREEN_ON).
     */
    suspend fun applyIncomingCallWake(
        pkg: String,
        userId: Int = AppTargetKey.USER_PRIMARY,
        preferences: HyperPushPreferences? = null,
        context: Context? = null
    ): CallWakeResult = withContext(Dispatchers.IO) {
        if (!VALID_PACKAGE_REGEX.matches(pkg) || !isShizukuReady()) {
            return@withContext CallWakeResult(
                fullScreenGranted = false,
                miuiLockScreenGranted = false
            )
        }

        val resolvedFromContext = context?.let { resolvePackageUid(it, pkg) }?.let { baseUid ->
            if (userId == USER_DUAL_APPS) computeDualUid(baseUid) else baseUid
        }
        val targetUid = resolvedFromContext ?: resolvePackageUidViaShell(pkg, userId)

        // 1. Anti-Freeze + Standby Exemption so HyperOS overnight freezer never suspends the app
        setStandbyBucketExemptOrActive(
            pkg = pkg,
            userId = userId,
            preferences = preferences,
            recordLog = false
        )
        exec("dumpsys deviceidle whitelist +$pkg", preferences, recordLog = false)
        exec("cmd appops set --user $userId $pkg RUN_IN_BACKGROUND allow", preferences, recordLog = false)
        exec("cmd appops set --user $userId $pkg RUN_ANY_IN_BACKGROUND allow", preferences, recordLog = false)

        // 2. Enforce ALL Android 14/15 UID-level & per-user lock-screen full-screen wake flags
        val fullScreenRes = exec(
            "cmd appops set --user $userId $pkg USE_FULL_SCREEN_INTENT allow",
            preferences,
            recordLog = false
        )
        if (targetUid != null) {
            exec(
                "cmd appops set --uid $targetUid USE_FULL_SCREEN_INTENT allow",
                preferences,
                recordLog = false
            )
            exec(
                "cmd netpolicy add restrict-background-whitelist $targetUid",
                preferences,
                recordLog = false
            )
        }
        exec(
            "cmd appops set --user $userId $pkg POST_NOTIFICATION allow",
            preferences,
            recordLog = false
        )
        exec(
            "cmd appops set --user $userId $pkg WAKE_LOCK allow",
            preferences,
            recordLog = false
        )
        exec(
            "cmd appops set --user $userId $pkg START_FOREGROUND allow",
            preferences,
            recordLog = false
        )
        exec(
            "cmd appops set --user $userId $pkg SYSTEM_ALERT_WINDOW allow",
            preferences,
            recordLog = false
        )

        val op10020 = exec(
            "cmd appops set --user $userId $pkg 10020 allow",
            preferences,
            recordLog = false
        )
        val op10021 = exec(
            "cmd appops set --user $userId $pkg 10021 allow",
            preferences,
            recordLog = false
        )
        exec(
            "cmd appops set --user $userId $pkg TURN_SCREEN_ON allow",
            preferences,
            recordLog = false
        )

        val miuiGranted = op10020.isAppOpCleanSuccess() && op10021.isAppOpCleanSuccess()
        CallWakeResult(
            fullScreenGranted = fullScreenRes.isAppOpCleanSuccess(),
            miuiLockScreenGranted = miuiGranted
        )
    }

    suspend fun applyCallWakeForApp(
        pkg: String,
        userId: Int = AppTargetKey.USER_PRIMARY,
        preferences: HyperPushPreferences? = null,
        context: Context? = null
    ): CallWakeResult = applyIncomingCallWake(
        pkg = pkg,
        userId = userId,
        preferences = preferences,
        context = context
    )

    /**
     * Incoming Call Wake: applies anti-freeze exemption + full-screen & lock-screen ring/pop-up ops
     * ONLY to selected Call Wake apps (supporting both user 0 and Dual --user 999).
     */
    suspend fun applyCallWakeFix(
        enabled: Boolean,
        selectedAppKeys: Set<String>,
        preferences: HyperPushPreferences? = null,
        silentReapply: Boolean = false,
        context: Context? = null
    ): CallWakeBatchResult = withContext(Dispatchers.IO) {
        if (!isShizukuReady() || selectedAppKeys.isEmpty()) {
            return@withContext CallWakeBatchResult(
                perAppResults = emptyMap(),
                allMiuiLockScreenGranted = false
            )
        }

        val perAppResults = LinkedHashMap<String, CallWakeResult>()
        if (enabled) {
            for (rawKey in selectedAppKeys) {
                val (userId, pkg) = AppTargetKey.parse(rawKey)
                if (!VALID_PACKAGE_REGEX.matches(pkg)) continue
                perAppResults[rawKey] = applyIncomingCallWake(
                    pkg = pkg,
                    userId = userId,
                    preferences = preferences,
                    context = context
                )
            }
            val allMiuiGranted = perAppResults.isNotEmpty() &&
                perAppResults.values.all { it.miuiLockScreenGranted }
            preferences?.appendCommandLog(
                EngineCommandLog(
                    timestampMs = System.currentTimeMillis(),
                    command = if (silentReapply) {
                        "call-wake --reapply (${perAppResults.size})"
                    } else {
                        "call-wake --allow (${perAppResults.size})"
                    },
                    success = true,
                    detail = if (allMiuiGranted) {
                        "Anti-freeze & lock-screen call wake locked"
                    } else {
                        "Anti-freeze & full-screen set; MIUI popup needs permission"
                    }
                )
            )
            CallWakeBatchResult(
                perAppResults = perAppResults,
                allMiuiLockScreenGranted = allMiuiGranted
            )
        } else {
            val resetOps = listOf(
                "USE_FULL_SCREEN_INTENT",
                "SYSTEM_ALERT_WINDOW",
                "WAKE_LOCK",
                "10020",
                "10021",
                "TURN_SCREEN_ON"
            )
            for (rawKey in selectedAppKeys) {
                val (userId, pkg) = AppTargetKey.parse(rawKey)
                if (!VALID_PACKAGE_REGEX.matches(pkg)) continue
                for (op in resetOps) {
                    exec(
                        "cmd appops set --user $userId $pkg $op default",
                        preferences,
                        recordLog = false
                    )
                }
            }
            preferences?.appendCommandLog(
                EngineCommandLog(
                    timestampMs = System.currentTimeMillis(),
                    command = "call-wake --default (${selectedAppKeys.size})",
                    success = true,
                    detail = "Reset ${selectedAppKeys.size} apps"
                )
            )
            CallWakeBatchResult(
                perAppResults = emptyMap(),
                allMiuiLockScreenGranted = false
            )
        }
    }

    /**
     * Per-App Anti-Freeze: keeps Global Kernel App Freezer ON (default), and unfreezes ONLY selected apps.
     */
    suspend fun applyAntiFreeze(
        context: Context,
        enabled: Boolean,
        selectedAppKeys: Set<String>,
        preferences: HyperPushPreferences? = null
    ): List<ShellResult> = withContext(Dispatchers.IO) {
        if (!isShizukuReady()) return@withContext emptyList()
        enforceKernelFreezerDefault(preferences)
        if (selectedAppKeys.isEmpty()) return@withContext emptyList()

        val results = mutableListOf<ShellResult>()
        val protectedSet = preferences?.getProtectedPackages().orEmpty()
        for (rawKey in selectedAppKeys) {
            val (userId, pkg) = AppTargetKey.parse(rawKey)
            if (!VALID_PACKAGE_REGEX.matches(pkg)) continue
            val baseUid = resolvePackageUid(context, pkg)
            val targetUid = baseUid?.let { if (userId == USER_DUAL_APPS) computeDualUid(it) else it }
            val userFlag = if (userId == USER_DUAL_APPS) "--user $USER_DUAL_APPS " else ""

            if (enabled) {
                val bucketRes = setStandbyBucketExemptOrActive(
                    pkg = pkg,
                    userId = userId,
                    preferences = preferences,
                    recordLog = false
                )
                if (bucketRes.success) results.add(bucketRes)

                val cmds = mutableListOf(
                    "dumpsys deviceidle whitelist +$pkg",
                    "am set-inactive ${userFlag}$pkg false",
                    "cmd appops set ${userFlag}$pkg RUN_IN_BACKGROUND allow",
                    "cmd appops set ${userFlag}$pkg RUN_ANY_IN_BACKGROUND allow",
                    "cmd appops set ${userFlag}$pkg START_FOREGROUND allow",
                    "cmd appops set --user $userId $pkg AUTO_REVOKE_PERMISSIONS_IF_UNUSED ignore"
                )
                if (targetUid != null) {
                    cmds.add("cmd netpolicy add restrict-background-whitelist $targetUid")
                }
                cmds.forEach { cmd ->
                    val res = exec(cmd, preferences, recordLog = false)
                    if (res.success) results.add(res)
                }
            } else if (rawKey !in protectedSet) {
                results.add(exec("dumpsys deviceidle whitelist -$pkg", preferences, recordLog = false))
                if (targetUid != null) {
                    results.add(exec("cmd netpolicy remove restrict-background-whitelist $targetUid", preferences, recordLog = false))
                }
            }
        }
        preferences?.appendCommandLog(
            EngineCommandLog(
                timestampMs = System.currentTimeMillis(),
                command = "anti-freeze ${if (enabled) "--lock" else "--clear"} (${selectedAppKeys.size})",
                success = true,
                detail = "Global freezer default; ${selectedAppKeys.size} apps"
            )
        )
        results
    }

    /**
     * Photos & Drive Cloud Backup Sync: screen-off background sync whitelist ONLY for selected apps.
     */
    suspend fun applyCloudBackupSync(
        context: Context,
        enabled: Boolean,
        selectedAppKeys: Set<String>,
        preferences: HyperPushPreferences? = null
    ): List<ShellResult> = withContext(Dispatchers.IO) {
        if (!isShizukuReady() || selectedAppKeys.isEmpty()) return@withContext emptyList()
        val results = mutableListOf<ShellResult>()
        val protectedSet = preferences?.getProtectedPackages().orEmpty()

        for (rawKey in selectedAppKeys) {
            val (userId, pkg) = AppTargetKey.parse(rawKey)
            if (!VALID_PACKAGE_REGEX.matches(pkg)) continue
            val baseUid = resolvePackageUid(context, pkg)
            val targetUid = baseUid?.let { if (userId == USER_DUAL_APPS) computeDualUid(it) else it }
            val userFlag = if (userId == USER_DUAL_APPS) "--user $USER_DUAL_APPS " else ""

            if (enabled) {
                val cmds = mutableListOf(
                    "dumpsys deviceidle whitelist +$pkg",
                    "am set-standby-bucket ${userFlag}$pkg active",
                    "cmd appops set ${userFlag}$pkg RUN_IN_BACKGROUND allow",
                    "cmd appops set ${userFlag}$pkg RUN_ANY_IN_BACKGROUND allow"
                )
                if (targetUid != null) {
                    cmds.add("cmd netpolicy add restrict-background-whitelist $targetUid")
                }
                cmds.forEach { cmd ->
                    val res = exec(cmd, preferences, recordLog = false)
                    if (res.success) results.add(res)
                }
            } else if (rawKey !in protectedSet) {
                results.add(exec("dumpsys deviceidle whitelist -$pkg", preferences, recordLog = false))
                if (targetUid != null) {
                    results.add(exec("cmd netpolicy remove restrict-background-whitelist $targetUid", preferences, recordLog = false))
                }
            }
        }
        preferences?.appendCommandLog(
            EngineCommandLog(
                timestampMs = System.currentTimeMillis(),
                command = "cloud-backup ${if (enabled) "--allow" else "--clear"} (${selectedAppKeys.size})",
                success = true,
                detail = "Applied to ${selectedAppKeys.size} apps"
            )
        )
        results
    }

    /**
     * Gboard in Passwords: disables MIUI Secure Keyboard override in password fields.
     */
    suspend fun applyGboardInPasswords(
        enabled: Boolean,
        preferences: HyperPushPreferences? = null
    ): ShellResult {
        val value = if (enabled) 0 else 1
        return exec("settings put secure enable_miui_security_ime $value", preferences)
    }

    /**
     * SMS OTP Auto-Fill: allows Google SMS retriever / bank OTP verification smoothly on China ROM.
     */
    suspend fun applySmsOtpAutoFill(
        context: Context,
        enabled: Boolean,
        preferences: HyperPushPreferences? = null
    ): ShellResult = withContext(Dispatchers.IO) {
        if (!isShizukuReady()) {
            return@withContext ShellResult(false, -1, "", "Shizuku not linked")
        }
        val modeWord = if (enabled) "allow" else "default"
        val otpTargets = listOf(
            "com.google.android.gms",
            "com.google.android.apps.messaging",
            "com.android.mms"
        ).filter { isPackageInstalled(context, it) }

        for (pkg in otpTargets) {
            exec("cmd appops set $pkg READ_SMS $modeWord", preferences = null, recordLog = false)
            exec("cmd appops set $pkg RECEIVE_SMS $modeWord", preferences = null, recordLog = false)
            if (enabled) {
                exec("cmd appops set $pkg RUN_IN_BACKGROUND allow", preferences = null, recordLog = false)
                setStandbyBucketExemptOrActive(
                    pkg = pkg,
                    userId = AppTargetKey.USER_PRIMARY,
                    preferences = null,
                    recordLog = false
                )
                exec("cmd appops set $pkg AUTO_REVOKE_PERMISSIONS_IF_UNUSED ignore", preferences = null, recordLog = false)
            }
        }
        exec(
            "settings put global miui_sms_otp_guard ${if (enabled) 0 else 1}",
            preferences = null,
            recordLog = false
        )
        preferences?.appendCommandLog(
            EngineCommandLog(
                timestampMs = System.currentTimeMillis(),
                command = "sms-otp-autofill ${if (enabled) "--enabled" else "--default"}",
                success = true,
                detail = if (enabled) "OTP auto-fill allowed" else "OTP default"
            )
        )
        ShellResult(true, 0, "OK", "")
    }

    suspend fun applyWifiSleepPolicy(
        enabled: Boolean,
        preferences: HyperPushPreferences? = null
    ): ShellResult {
        val value = if (enabled) 2 else 0
        return exec("settings put global wifi_sleep_policy $value", preferences)
    }

    suspend fun applyRamTuning(
        enabled: Boolean,
        preferences: HyperPushPreferences? = null
    ): ShellResult {
        val cmd = if (enabled) {
            "device_config put activity_manager max_cached_processes 64"
        } else {
            "device_config delete activity_manager max_cached_processes"
        }
        return exec(cmd, preferences)
    }

    suspend fun applyDisableAppStandby(
        enabled: Boolean,
        preferences: HyperPushPreferences? = null
    ): ShellResult {
        val value = if (enabled) 0 else 1
        return exec("settings put global app_standby_enabled $value", preferences)
    }

    suspend fun applyBypassPhantomKiller(
        enabled: Boolean,
        preferences: HyperPushPreferences? = null
    ): ShellResult = withContext(Dispatchers.IO) {
        if (!isShizukuReady()) {
            return@withContext ShellResult(false, -1, "", "Shizuku not linked")
        }
        val cmds = if (enabled) {
            listOf(
                "settings put global settings_enable_monitor_phantom_procs false",
                "device_config put activity_manager max_phantom_processes 2147483647"
            )
        } else {
            listOf(
                "settings put global settings_enable_monitor_phantom_procs true",
                "device_config delete activity_manager max_phantom_processes"
            )
        }
        val results = cmds.map { exec(it, preferences) }
        results.firstOrNull { !it.success } ?: results.last()
    }

    suspend fun getStandbyBucket(
        pkg: String,
        userId: Int = AppTargetKey.USER_PRIMARY
    ): String = withContext(Dispatchers.IO) {
        if (!VALID_PACKAGE_REGEX.matches(pkg) || !isShizukuReady()) {
            return@withContext "UNK"
        }
        val res = exec(
            command = "am get-standby-bucket --user $userId $pkg",
            preferences = null,
            recordLog = false
        )
        if (!res.success || res.output.isBlank()) {
            return@withContext "UNK"
        }
        val raw = res.output.trim().lowercase()
        val num = raw.filter { it.isDigit() }.toIntOrNull()
        when {
            num != null -> when {
                num <= 5 -> "EXEMPT"
                num <= 10 -> "ACTIVE"
                num <= 20 -> "WORKING"
                num <= 30 -> "FREQUENT"
                num <= 40 -> "RARE"
                num >= 45 -> "RESTRICTED"
                else -> "RESTRICTED"
            }
            raw.contains("exempt") -> "EXEMPT"
            raw.contains("active") -> "ACTIVE"
            raw.contains("working") -> "WORKING"
            raw.contains("frequent") -> "FREQUENT"
            raw.contains("rare") -> "RARE"
            raw.contains("restricted") || raw.contains("never") -> "RESTRICTED"
            else -> "UNK"
        }
    }

    /**
     * Checks each protected app's live standby bucket and immediately restores any app that
     * drifted out of EXEMPT/ACTIVE (numeric bucket > 10: WORKING, FREQUENT, RARE, RESTRICTED).
     */
    suspend fun healDriftedProtectedApps(
        context: Context,
        protectedKeys: Set<String>,
        preferences: HyperPushPreferences
    ): Int = withContext(Dispatchers.IO) {
        if (!isShizukuReady() || protectedKeys.isEmpty()) {
            return@withContext 0
        }
        val driftedBuckets = setOf("WORKING", "FREQUENT", "RARE", "RESTRICTED")
        var healedCount = 0
        for (rawKey in protectedKeys) {
            val (userId, pkg) = AppTargetKey.parse(rawKey)
            if (!VALID_PACKAGE_REGEX.matches(pkg)) continue
            val currentBucket = getStandbyBucket(pkg, userId)
            if (currentBucket in driftedBuckets) {
                protectApp(
                    context = context,
                    pkg = pkg,
                    userId = userId,
                    preferences = null
                )
                preferences.appendCommandLog(
                    EngineCommandLog(
                        timestampMs = System.currentTimeMillis(),
                        command = "auto-heal $pkg (DRIFT -> EXEMPT)",
                        success = true,
                        detail = "Restored standby bucket to EXEMPT (5)"
                    )
                )
                healedCount++
            }
        }
        healedCount
    }

    /**
     * On-Demand Contacts Sync Guard: combines system contacts sync providers + selected user apps.
     */
    suspend fun applyContactsSyncGuard(
        context: Context,
        enabled: Boolean,
        selectedAppKeys: Set<String> = emptySet(),
        preferences: HyperPushPreferences? = null
    ): List<ShellResult> = withContext(Dispatchers.IO) {
        if (!isShizukuReady()) return@withContext emptyList()

        val effectiveKeys = LinkedHashSet<String>()
        SYSTEM_CONTACTS_PACKAGES.filter { isPackageInstalled(context, it) }.forEach {
            effectiveKeys.add(AppTargetKey.of(it, AppTargetKey.USER_PRIMARY))
        }
        selectedAppKeys.forEach { effectiveKeys.add(AppTargetKey.normalize(it)) }

        val results = mutableListOf<ShellResult>()
        val protectedUserKeys = preferences?.getProtectedPackages() ?: emptySet()

        if (enabled) {
            val ops = listOf("RUN_IN_BACKGROUND", "READ_CONTACTS", "GET_ACCOUNTS")
            for (rawKey in effectiveKeys) {
                val (userId, pkg) = AppTargetKey.parse(rawKey)
                if (!VALID_PACKAGE_REGEX.matches(pkg)) continue

                val wlRes = exec("dumpsys deviceidle whitelist +$pkg", preferences, recordLog = false)
                if (wlRes.success) results.add(wlRes)

                for (op in ops) {
                    val cmd = "cmd appops set --user $userId $pkg $op allow"
                    val res = exec(cmd, preferences, recordLog = false)
                    if (res.success) results.add(res)
                }
            }
        } else {
            val guardedPkgs = protectedUserKeys.map { AppTargetKey.parse(it).second }.toSet()
            for (rawKey in effectiveKeys) {
                val (_, pkg) = AppTargetKey.parse(rawKey)
                if (pkg !in guardedPkgs && VALID_PACKAGE_REGEX.matches(pkg)) {
                    val res = exec("dumpsys deviceidle whitelist -$pkg", preferences, recordLog = false)
                    if (res.success) results.add(res)
                }
            }
        }

        preferences?.appendCommandLog(
            EngineCommandLog(
                timestampMs = System.currentTimeMillis(),
                command = "contacts-guard ${if (enabled) "--lock" else "--clear"} (${effectiveKeys.size})",
                success = true,
                detail = if (enabled) "Applied to ${effectiveKeys.size} targets" else "Cleared"
            )
        )
        results
    }

    suspend fun triggerContactsSyncNow(
        context: Context,
        preferences: HyperPushPreferences? = null
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            ContentResolver.setMasterSyncAutomatically(true)
        }
        runCatching {
            val extras = Bundle().apply {
                putBoolean(ContentResolver.SYNC_EXTRAS_MANUAL, true)
                putBoolean(ContentResolver.SYNC_EXTRAS_EXPEDITED, true)
            }
            ContentResolver.requestSync(null, ContactsContract.AUTHORITY, extras)
        }

        if (isShizukuReady()) {
            if (preferences?.isContactsSyncGuardEnabled() != false) {
                val resolvedContactsTargets = PushEngineController.resolveInstalledTargetKeys(
                    context = context,
                    candidatePackages = DEFAULT_CONTACTS_USER_PACKAGES,
                    includeDualApps = true
                )
                applyContactsSyncGuard(
                    context = context,
                    enabled = true,
                    selectedAppKeys = resolvedContactsTargets,
                    preferences = preferences
                )
            }
            val nudgeCommands = listOf(
                "cmd content call --uri content://com.android.contacts --method sync",
                "am broadcast -a com.android.sync.SYNC_CONN_STATUS_CHANGED",
                "am broadcast -a android.intent.action.SYNC --es authority com.android.contacts"
            )
            nudgeCommands.forEach { cmd ->
                exec(cmd, preferences = null, recordLog = false)
            }
        }

        preferences?.appendCommandLog(
            EngineCommandLog(
                timestampMs = System.currentTimeMillis(),
                command = "contacts-sync --on-demand",
                success = true,
                detail = "Contacts sync triggered"
            )
        )
        true
    }

    suspend fun runPushDiagnostic(
        context: Context,
        preferences: HyperPushPreferences? = null
    ): PushDiagnosticResult = withContext(Dispatchers.IO) {
        coroutineScope {
            val gmsDeferred = async {
                isPackageInstalledAndEnabled(context, "com.google.android.gms")
            }
            val gsfDeferred = async {
                isPackageInstalledAndEnabled(context, "com.google.android.gsf")
            }
            val probeDeferred = async {
                val probe = PushLatencyProber.probeMtalk5228()
                preferences?.setLastFcmLatencyMs(probe.latencyMs)
                preferences?.setLastFcmPort(probe.port)
                preferences?.recordTelemetryCycle(success = probe.reachable, nowMs = probe.timestampMs)
                probe
            }
            val dozeDeferred = async {
                if (isShizukuReady()) {
                    checkDozeStatus(preferences, recordLog = false)
                } else {
                    preferences?.getDozeStatusLabel() ?: "Unknown"
                }
            }

            val gmsOk = gmsDeferred.await()
            val gsfOk = gsfDeferred.await()
            val probe = probeDeferred.await()
            val dozeLabel = dozeDeferred.await()
            val dozeOff = dozeLabel.equals("DEEP OFF", ignoreCase = true) ||
                dozeLabel.equals("ALL OFF", ignoreCase = true) ||
                dozeLabel.equals("Disabled", ignoreCase = true)

            PushDiagnosticResult(
                gmsInstalled = gmsOk,
                gsfInstalled = gsfOk,
                port5228Reachable = probe.reachable,
                fcmLatencyMs = probe.latencyMs,
                fcmPort = probe.port,
                dozeDisabled = dozeOff,
                dozeLabel = dozeLabel
            )
        }
    }

    suspend fun applyAllProtections(
        context: Context,
        packages: Set<String>,
        disableDoze: Boolean,
        lockGms: Boolean
    ): BatchApplyResult = withContext(Dispatchers.IO) {
        val prefs = HyperPushPreferences(context)

        if (!isShizukuReady()) {
            prefs.appendCommandLog(
                EngineCommandLog(
                    timestampMs = System.currentTimeMillis(),
                    command = "applyAllProtections",
                    success = false,
                    detail = "Shizuku not linked"
                )
            )
            prefs.recordTelemetryCycle(success = false)
            return@withContext BatchApplyResult(
                allSucceeded = false,
                summary = "Shizuku not linked — grant access first",
                dozeStatus = prefs.getDozeStatusLabel()
            )
        }

        var allOk = true
        val summaryParts = mutableListOf<String>()

        if (disableDoze) {
            val res = disableDoze(prefs)
            if (res.success) {
                val dozeLabel = if (prefs.getDozeModeType() == HyperPushPreferences.DOZE_MODE_ALL) {
                    "All Doze Off"
                } else {
                    "Deep Doze Off"
                }
                summaryParts.add(dozeLabel)
            } else {
                allOk = false
            }
        } else {
            val res = enableDoze(prefs)
            if (res.success) {
                summaryParts.add("Doze Default")
            } else {
                allOk = false
            }
        }

        // Enforce Zero-Lag battery defaults
        enforceKernelFreezerDefault(prefs)
        if (!prefs.isRamTuningEnabled()) {
            exec("device_config delete activity_manager max_cached_processes", prefs, recordLog = false)
        } else {
            applyRamTuning(enabled = true, preferences = prefs)
        }

        var gmsLocked = false
        if (lockGms) {
            val gmsResults = lockGms(context, prefs)
            if (gmsResults.all { it.success }) {
                gmsLocked = true
            } else {
                if (gmsResults.any { it.success }) gmsLocked = true
                allOk = false
            }
        }

        // Apply enabled China-to-Global & per-feature rules using 1-tap Auto-Detect (manual picker only on Prevent App Freeze)
        if (prefs.isDownloadGuardEnabled()) {
            val downloadTargets = PushEngineController.resolveInstalledTargetKeys(
                context = context,
                candidatePackages = DEFAULT_DOWNLOAD_BROWSER_PACKAGES,
                includeDualApps = false
            )
            applyDownloadGuard(context, enabled = true, selectedAppKeys = downloadTargets, preferences = prefs)
        }
        if (prefs.isCallWakeFixEnabled()) {
            val callWakeTargets = PushEngineController.resolveInstalledTargetKeys(
                context = context,
                candidatePackages = DEFAULT_CALL_WAKE_PACKAGES,
                includeDualApps = true
            )
            applyCallWakeFix(enabled = true, selectedAppKeys = callWakeTargets, preferences = prefs, context = context)
        }
        if (prefs.isPreventAppFreezeEnabled() && prefs.getAntiFreezeApps().isNotEmpty()) {
            applyAntiFreeze(context, enabled = true, selectedAppKeys = prefs.getAntiFreezeApps(), preferences = prefs)
        }
        if (prefs.isCloudBackupSyncEnabled()) {
            val cloudTargets = PushEngineController.resolveInstalledTargetKeys(
                context = context,
                candidatePackages = DEFAULT_CLOUD_BACKUP_PACKAGES,
                includeDualApps = false
            )
            applyCloudBackupSync(context, enabled = true, selectedAppKeys = cloudTargets, preferences = prefs)
        }
        if (prefs.isContactsSyncGuardEnabled()) {
            val contactsTargets = PushEngineController.resolveInstalledTargetKeys(
                context = context,
                candidatePackages = DEFAULT_CONTACTS_USER_PACKAGES,
                includeDualApps = true
            )
            applyContactsSyncGuard(context, enabled = true, selectedAppKeys = contactsTargets, preferences = prefs)
        }
        if (prefs.isGboardInPasswordsEnabled()) {
            applyGboardInPasswords(enabled = true, preferences = prefs)
        }
        if (prefs.isSmsOtpAutoFillEnabled()) {
            applySmsOtpAutoFill(context, enabled = true, preferences = prefs)
        }
        if (prefs.isWifiAlwaysOnEnabled()) {
            applyWifiSleepPolicy(enabled = true, preferences = prefs)
        }
        if (prefs.isDisableAppStandbyEnabled()) {
            applyDisableAppStandby(enabled = true, preferences = prefs)
        }
        if (prefs.isBypassPhantomKillerEnabled()) {
            applyBypassPhantomKiller(enabled = true, preferences = prefs)
        }

        var lockedAppsCount = 0
        packages.forEach { rawKey ->
            val (userId, pkg) = AppTargetKey.parse(rawKey)
            val appResults = protectApp(context, pkg, userId = userId, preferences = prefs)
            if (appResults.all { it.success }) {
                lockedAppsCount++
            } else {
                if (appResults.any { it.success }) lockedAppsCount++
                allOk = false
            }
        }

        val lockTargetPart = when {
            gmsLocked && lockedAppsCount > 0 ->
                "GMS + $lockedAppsCount ${if (lockedAppsCount == 1) "app" else "apps"} locked"
            gmsLocked -> "GMS stack locked"
            lockedAppsCount > 0 ->
                "$lockedAppsCount ${if (lockedAppsCount == 1) "app" else "apps"} locked"
            else -> null
        }
        if (lockTargetPart != null) {
            summaryParts.add(lockTargetPart)
        }

        val dozeStatus = checkDozeStatus(prefs, recordLog = false)
        prefs.recordTelemetryCycle(success = allOk)
        val summary = if (summaryParts.isNotEmpty()) {
            summaryParts.joinToString(" • ")
        } else if (allOk) {
            "Shizuku rules applied"
        } else {
            "Applied with errors — check log"
        }

        BatchApplyResult(
            allSucceeded = allOk,
            summary = summary,
            dozeStatus = dozeStatus
        )
    }
}
