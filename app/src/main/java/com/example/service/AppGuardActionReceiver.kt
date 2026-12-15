package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.example.core.ShizukuShellExecutor
import com.example.data.AppTargetKey
import com.example.data.EngineCommandLog
import com.example.data.HyperPushPreferences
import com.example.widget.HyperPushWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Internal (non-exported) BroadcastReceiver for 1-tap "Protect" notification actions
 * triggered by New App Auto-Guard (PACKAGE_ADDED) and Unlock-Burst Freeze Detector.
 */
class AppGuardActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ACTION_PROTECT_APP) return
        val pkg = intent.getStringExtra(EXTRA_PACKAGE_NAME)?.trim().orEmpty()
        if (pkg.isEmpty()) return

        val appName = intent.getStringExtra(EXTRA_APP_NAME)?.trim().takeIf { !it.isNullOrEmpty() } ?: pkg
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, -1)
        val source = intent.getStringExtra(EXTRA_SOURCE)?.trim().takeIf { !it.isNullOrEmpty() } ?: "auto-guard"

        val appContext = context.applicationContext
        if (notificationId >= 0) {
            runCatching { NotificationManagerCompat.from(appContext).cancel(notificationId) }
        }

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val prefs = HyperPushPreferences(appContext)
                prefs.addProtectedPackage(pkg, AppTargetKey.USER_PRIMARY)
                val targetKey = AppTargetKey.of(pkg, AppTargetKey.USER_PRIMARY)

                if (ShizukuShellExecutor.isShizukuReady()) {
                    ShizukuShellExecutor.protectApp(
                        context = appContext,
                        pkg = pkg,
                        userId = AppTargetKey.USER_PRIMARY,
                        preferences = null
                    )
                    ShizukuShellExecutor.protectWorkProfileMirrors(
                        context = appContext,
                        protectedKeys = setOf(targetKey),
                        preferences = null
                    )
                    ShizukuShellExecutor.applyAntiFreeze(
                        context = appContext,
                        enabled = true,
                        selectedAppKeys = setOf(targetKey),
                        preferences = null
                    )
                }

                prefs.appendCommandLog(
                    EngineCommandLog(
                        timestampMs = System.currentTimeMillis(),
                        command = "auto-guard-protect $pkg",
                        success = true,
                        detail = "Added $appName to Prevent App Freeze ($source)"
                    )
                )
                HyperPushWidgetProvider.requestUpdate(appContext)
            } finally {
                runCatching { pendingResult.finish() }
            }
        }
    }

    companion object {
        const val ACTION_PROTECT_APP = "com.hyperpush.app.action.PROTECT_APP_FROM_NOTIFICATION"
        const val EXTRA_PACKAGE_NAME = "extra_package_name"
        const val EXTRA_APP_NAME = "extra_app_name"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
        const val EXTRA_SOURCE = "extra_source"
    }
}
