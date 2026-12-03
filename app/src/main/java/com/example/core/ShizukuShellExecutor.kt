package com.example.core

import android.content.Context
import android.content.pm.PackageManager
import com.example.data.AppTargetKey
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
    val dozeDisabled: Boolean = false,
    val dozeLabel: String = "UNK"
)

object ShizukuShellExecutor {

    private val GOOGLE_PUSH_PACKAGES = listOf(
        "com.google.android.gms",
        "com.google.android.gsf",
        "com.android.vending"
    )
    private val DUAL_GMS_PACKAGES = listOf(
        "com.google.android.gms",
        "com.google.android.gsf"
    )
    val DOWNLOAD_GUARD_PACKAGES = listOf(
        "com.android.providers.downloads",
        "com.android.providers.downloads.ui",
        "com.android.chrome",
        "com.brave.browser",
        "com.microsoft.emmx",
        "org.mozilla.firefox",
        "com.opera.browser"
    )
    // Strictly limited ONLY to Xiaomi ad & analytics telemetry — NEVER touch securitycenter, finddevice, or systemui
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
        val socket = Socket()
        val reachable = try {
            socket.connect(InetSocketAddress("mtalk.google.com", 5228), 1_500)
            socket.isConnected
        } catch (_: Throwable) {
            false
        } finally {
            runCatching { socket.close() }
        }
        preferences?.recordTelemetryCycle(success = reachable)
        reachable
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
                // Close stdin immediately so sh never blocks waiting for input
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

    suspend fun disableDoze(preferences: HyperPushPreferences? = null): ShellResult {
        val dozeMode = preferences?.getDozeModeType() ?: HyperPushPreferences.DOZE_MODE_DEEP_ONLY
        val disableFreezer = preferences?.isDisableAppFreezer() ?: false
        val dozeCommand = if (dozeMode == HyperPushPreferences.DOZE_MODE_ALL) {
            "dumpsys deviceidle disable all"
        } else {
            "dumpsys deviceidle disable deep"
        }

        if (!isShizukuReady()) {
            return exec(dozeCommand, preferences)
        }

        val dozeRes = exec(dozeCommand, preferences)
        var freezerRes: ShellResult? = null
        var deviceConfigRes: ShellResult? = null
        if (disableFreezer) {
            freezerRes = exec("settings put global cached_apps_freezer disabled", preferences)
            deviceConfigRes = exec(
                "device_config put activity_manager_native_boot use_freezer false",
                preferences
            )
        }
        if (dozeRes.success) {
            val statusLabel = if (dozeMode == HyperPushPreferences.DOZE_MODE_ALL) {
                "ALL OFF"
            } else {
                "DEEP OFF"
            }
            preferences?.setDozeStatusLabel(statusLabel)
        }
        return if (dozeRes.success) {
            dozeRes
        } else {
            listOfNotNull(dozeRes, freezerRes, deviceConfigRes).firstOrNull { it.success } ?: dozeRes
        }
    }

    suspend fun enableDoze(preferences: HyperPushPreferences? = null): ShellResult {
        if (!isShizukuReady()) {
            return exec("dumpsys deviceidle enable all", preferences)
        }
        val dozeRes = exec("dumpsys deviceidle enable all", preferences)
        exec("settings put global cached_apps_freezer default", preferences)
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
        exec("device_config put activity_manager_native_boot use_freezer true", preferences)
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
            val commands = listOf(
                "dumpsys deviceidle whitelist +$pkg",
                "am set-standby-bucket $pkg active",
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
        }

        // If Xiaomi Dual Apps user 999 exists, also lock GMS & GSF for user 999 silently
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
                val dualCommands = listOf(
                    "am set-standby-bucket --user $USER_DUAL_APPS $pkg active",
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

        val callWakeFix = preferences?.isCallWakeFixEnabled() ?: true
        val baseUid = resolvePackageUid(context, pkg)
        val commands = if (userId == USER_DUAL_APPS) {
            val dualUid = baseUid?.let { computeDualUid(it) }
            mutableListOf(
                "am set-standby-bucket --user $USER_DUAL_APPS $pkg active",
                "am set-inactive --user $USER_DUAL_APPS $pkg false",
                "cmd appops set --user $USER_DUAL_APPS $pkg RUN_IN_BACKGROUND allow",
                "cmd appops set --user $USER_DUAL_APPS $pkg RUN_ANY_IN_BACKGROUND allow",
                "cmd appops set --user $USER_DUAL_APPS $pkg START_FOREGROUND allow",
                "cmd appops set --user $USER_DUAL_APPS $pkg WAKE_LOCK allow"
            ).apply {
                if (callWakeFix) {
                    add("cmd appops set --user $USER_DUAL_APPS $pkg SYSTEM_ALERT_WINDOW allow")
                }
                if (dualUid != null) {
                    add("cmd netpolicy add restrict-background-whitelist $dualUid")
                }
                add("dumpsys deviceidle whitelist +$pkg")
            }
        } else {
            mutableListOf(
                "dumpsys deviceidle whitelist +$pkg",
                "am set-standby-bucket $pkg active",
                "am set-inactive $pkg false",
                "cmd appops set $pkg RUN_IN_BACKGROUND allow",
                "cmd appops set $pkg RUN_ANY_IN_BACKGROUND allow",
                "cmd appops set $pkg START_FOREGROUND allow",
                "cmd appops set $pkg WAKE_LOCK allow"
            ).apply {
                if (callWakeFix) {
                    add("cmd appops set $pkg SYSTEM_ALERT_WINDOW allow")
                }
                if (baseUid != null) {
                    add("cmd netpolicy add restrict-background-whitelist $baseUid")
                }
            }
        }

        val results = commands.map { exec(it, preferences) }

        if (callWakeFix) {
            val turnScreenOnCmd = if (userId == USER_DUAL_APPS) {
                "cmd appops set --user $USER_DUAL_APPS $pkg TURN_SCREEN_ON allow"
            } else {
                "cmd appops set $pkg TURN_SCREEN_ON allow"
            }
            val turnScreenOnRes = exec(turnScreenOnCmd, preferences, recordLog = false)
            if (turnScreenOnRes.success) {
                preferences?.appendCommandLog(
                    EngineCommandLog(
                        timestampMs = System.currentTimeMillis(),
                        command = turnScreenOnCmd,
                        success = true,
                        detail = turnScreenOnRes.output
                    )
                )
            }
        }

        // Best-effort silent MIUI Autostart op: ignore failure and never log ERR if unsupported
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

    suspend fun applyDownloadGuard(
        context: Context,
        enabled: Boolean,
        preferences: HyperPushPreferences? = null
    ): List<ShellResult> = withContext(Dispatchers.IO) {
        val installedTargets = DOWNLOAD_GUARD_PACKAGES.filter { isPackageInstalled(context, it) }
        if (!isShizukuReady()) {
            val fallbackPkg = installedTargets.firstOrNull() ?: "com.android.providers.downloads"
            val cmd = if (enabled) {
                "dumpsys deviceidle whitelist +$fallbackPkg"
            } else {
                "dumpsys deviceidle whitelist -$fallbackPkg"
            }
            return@withContext listOf(exec(cmd, preferences))
        }

        val results = mutableListOf<ShellResult>()
        for (pkg in installedTargets) {
            val uid = resolvePackageUid(context, pkg)
            if (enabled) {
                val commands = mutableListOf(
                    "dumpsys deviceidle whitelist +$pkg",
                    "am set-standby-bucket $pkg active",
                    "am set-inactive $pkg false",
                    "cmd appops set $pkg RUN_IN_BACKGROUND allow",
                    "cmd appops set $pkg RUN_ANY_IN_BACKGROUND allow",
                    "cmd appops set $pkg START_FOREGROUND allow",
                    "cmd appops set $pkg WAKE_LOCK allow"
                )
                if (uid != null) {
                    commands.add("cmd netpolicy add restrict-background-whitelist $uid")
                }
                commands.forEach { cmd ->
                    results.add(exec(cmd, preferences))
                }
            } else {
                results.add(exec("dumpsys deviceidle whitelist -$pkg", preferences))
                if (uid != null) {
                    results.add(exec("cmd netpolicy remove restrict-background-whitelist $uid", preferences))
                }
            }
        }
        results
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
                num <= 10 -> "ACTIVE"
                num <= 20 -> "WORKING"
                num <= 30 -> "FREQUENT"
                num <= 40 -> "RARE"
                else -> "RESTRICTED"
            }
            raw.contains("active") -> "ACTIVE"
            raw.contains("working") -> "WORKING"
            raw.contains("frequent") -> "FREQUENT"
            raw.contains("rare") -> "RARE"
            raw.contains("restricted") || raw.contains("never") -> "RESTRICTED"
            else -> "UNK"
        }
    }

    suspend fun applyAdCleaner(
        enabled: Boolean,
        preferences: HyperPushPreferences? = null
    ): List<ShellResult> = withContext(Dispatchers.IO) {
        if (!isShizukuReady()) {
            val firstPkg = SAFE_AD_PACKAGES.first()
            val cmd = if (enabled) {
                "pm disable-user --user 0 $firstPkg"
            } else {
                "pm enable $firstPkg"
            }
            return@withContext listOf(exec(cmd, preferences))
        }

        val results = mutableListOf<ShellResult>()
        for (pkg in SAFE_AD_PACKAGES) {
            if (enabled) {
                val disableCandidates = listOf(
                    "pm disable-user --user 0 $pkg",
                    "pm uninstall -k --user 0 $pkg",
                    "pm suspend --user 0 $pkg"
                )
                var chosenRes: ShellResult? = null
                var chosenCmd: String = disableCandidates.first()
                for (candidate in disableCandidates) {
                    val res = exec(candidate, preferences, recordLog = false)
                    chosenRes = res
                    chosenCmd = candidate
                    if (res.success) break
                }
                val finalRes = chosenRes ?: ShellResult(false, -1, "", "Failed to disable $pkg")
                preferences?.appendCommandLog(
                    EngineCommandLog(
                        timestampMs = System.currentTimeMillis(),
                        command = chosenCmd,
                        success = finalRes.success,
                        detail = if (finalRes.success) finalRes.output else finalRes.error
                    )
                )
                results.add(finalRes)
            } else {
                val restoreCommands = listOf(
                    "cmd package install-existing $pkg",
                    "pm unsuspend --user 0 $pkg",
                    "pm enable $pkg"
                )
                val pkgResults = restoreCommands.map { cmd ->
                    exec(cmd, preferences, recordLog = true)
                }
                val best = pkgResults.lastOrNull { it.success } ?: pkgResults.last()
                results.add(best)
            }
        }
        results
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
            val portDeferred = async {
                checkFcmSocketReachable(preferences)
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
            val portOk = portDeferred.await()
            val dozeLabel = dozeDeferred.await()
            val dozeOff = dozeLabel.equals("DEEP OFF", ignoreCase = true) ||
                dozeLabel.equals("ALL OFF", ignoreCase = true) ||
                dozeLabel.equals("Disabled", ignoreCase = true)

            PushDiagnosticResult(
                gmsInstalled = gmsOk,
                gsfInstalled = gsfOk,
                port5228Reachable = portOk,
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
                val freezerSuffix = if (prefs.isDisableAppFreezer()) " + Freezer Off" else ""
                summaryParts.add("$dozeLabel$freezerSuffix")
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

        var gmsLocked = false
        if (lockGms) {
            val gmsResults = lockGms(context, prefs)
            if (gmsResults.all { it.success }) {
                gmsLocked = true
            } else {
                if (gmsResults.any { it.success }) {
                    gmsLocked = true
                }
                allOk = false
            }
        }

        if (prefs.isDownloadGuardEnabled()) {
            applyDownloadGuard(context, enabled = true, preferences = prefs)
        }
        if (prefs.isWifiAlwaysOnEnabled()) {
            applyWifiSleepPolicy(enabled = true, preferences = prefs)
        }
        if (prefs.isRamTuningEnabled()) {
            applyRamTuning(enabled = true, preferences = prefs)
        }
        if (prefs.isAdCleanerEnabled()) {
            applyAdCleaner(enabled = true, preferences = prefs)
        }

        var lockedAppsCount = 0
        packages.forEach { rawKey ->
            val (userId, pkg) = AppTargetKey.parse(rawKey)
            val appResults = protectApp(context, pkg, userId = userId, preferences = prefs)
            if (appResults.all { it.success }) {
                lockedAppsCount++
            } else {
                if (appResults.any { it.success }) {
                    lockedAppsCount++
                }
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
