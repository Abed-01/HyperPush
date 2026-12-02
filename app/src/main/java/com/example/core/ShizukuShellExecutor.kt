package com.example.core

import android.content.Context
import android.content.pm.PackageManager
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

object ShizukuShellExecutor {

    private const val GMS_PACKAGE = "com.google.android.gms"
    private const val POWERKEEPER_PACKAGE = "com.miui.powerkeeper"
    private const val COMMAND_TIMEOUT_MS = 10_000L
    private val VALID_PACKAGE_REGEX = Regex("^[a-zA-Z0-9._]+$")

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
            "pm suspend --user 0 $POWERKEEPER_PACKAGE",
            "pm uninstall -k --user 0 $POWERKEEPER_PACKAGE"
        )
        var lastResult = ShellResult(
            success = false,
            exitCode = -1,
            output = "",
            error = "Failed to disable PowerKeeper"
        )
        for (command in commands) {
            val result = exec(command, preferences, recordLog = true)
            lastResult = result
            if (result.success) {
                preferences?.setPowerKeeperDisabled(true)
                return result
            }
        }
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

        if (!enabledResult.success && !disabledResult.success) {
            return preferences?.isPowerKeeperDisabled() ?: false
        }

        val inDisabledList = disabledResult.success &&
            disabledResult.output.contains(POWERKEEPER_PACKAGE)
        val missingFromEnabledList = enabledResult.success &&
            enabledResult.output.isNotBlank() &&
            !enabledResult.output.contains(POWERKEEPER_PACKAGE)

        val disabled = inDisabledList || missingFromEnabledList
        preferences?.setPowerKeeperDisabled(disabled)
        return disabled
    }

    suspend fun disableDeepDoze(preferences: HyperPushPreferences? = null): ShellResult {
        val result = exec("dumpsys deviceidle disable", preferences)
        if (result.success) {
            preferences?.setDozeStatusLabel("Disabled")
        }
        return result
    }

    suspend fun enableDeepDoze(preferences: HyperPushPreferences? = null): ShellResult {
        val result = exec("dumpsys deviceidle enable", preferences)
        if (result.success) {
            preferences?.setDozeStatusLabel("Enabled")
        }
        return result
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
            when {
                normalized == "0" || normalized.contains("false") || normalized.contains("disabled") ->
                    "Disabled"
                normalized == "1" || normalized.contains("true") || normalized.contains("enabled") ->
                    "Enabled"
                else -> "Unknown"
            }
        }
        preferences?.setDozeStatusLabel(parsed)
        return parsed
    }

    suspend fun lockGoogleFcm(preferences: HyperPushPreferences? = null): List<ShellResult> {
        val commands = listOf(
            "dumpsys deviceidle whitelist +$GMS_PACKAGE",
            "am set-standby-bucket $GMS_PACKAGE active",
            "cmd appops set $GMS_PACKAGE RUN_IN_BACKGROUND allow",
            "cmd appops set $GMS_PACKAGE RUN_ANY_IN_BACKGROUND allow"
        )
        return commands.map { exec(it, preferences) }
    }

    suspend fun protectApp(
        pkg: String,
        preferences: HyperPushPreferences? = null
    ): List<ShellResult> {
        if (!VALID_PACKAGE_REGEX.matches(pkg)) {
            return listOf(ShellResult(false, -1, "", "Invalid package name"))
        }
        val commands = listOf(
            "dumpsys deviceidle whitelist +$pkg",
            "am set-standby-bucket $pkg active",
            "cmd appops set $pkg RUN_IN_BACKGROUND allow",
            "cmd appops set $pkg RUN_ANY_IN_BACKGROUND allow"
        )
        return commands.map { exec(it, preferences) }
    }

    suspend fun unprotectApp(
        pkg: String,
        preferences: HyperPushPreferences? = null
    ): ShellResult {
        if (!VALID_PACKAGE_REGEX.matches(pkg)) {
            return ShellResult(false, -1, "", "Invalid package name")
        }
        return exec("dumpsys deviceidle whitelist -$pkg", preferences)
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
            return@withContext BatchApplyResult(
                allSucceeded = false,
                summary = "Shizuku not linked — grant access first",
                dozeStatus = prefs.getDozeStatusLabel()
            )
        }

        var allOk = true
        val summaryParts = mutableListOf<String>()

        if (disableDoze) {
            val res = disableDeepDoze(prefs)
            if (res.success) {
                summaryParts.add("Doze Disabled")
            } else {
                allOk = false
            }
        } else {
            val res = enableDeepDoze(prefs)
            if (res.success) {
                summaryParts.add("Doze Default")
            } else {
                allOk = false
            }
        }

        var gmsLocked = false
        if (lockGms) {
            val gmsResults = lockGoogleFcm(prefs)
            if (gmsResults.all { it.success }) {
                gmsLocked = true
            } else {
                allOk = false
            }
        }

        var lockedAppsCount = 0
        packages.forEach { pkg ->
            val appResults = protectApp(pkg, prefs)
            if (appResults.all { it.success }) {
                lockedAppsCount++
            } else {
                allOk = false
            }
        }

        val lockTargetPart = when {
            gmsLocked && lockedAppsCount > 0 ->
                "GMS + $lockedAppsCount ${if (lockedAppsCount == 1) "app" else "apps"} locked"
            gmsLocked -> "GMS locked"
            lockedAppsCount > 0 ->
                "$lockedAppsCount ${if (lockedAppsCount == 1) "app" else "apps"} locked"
            else -> null
        }
        if (lockTargetPart != null) {
            summaryParts.add(lockTargetPart)
        }

        val dozeStatus = checkDozeStatus(prefs)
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
