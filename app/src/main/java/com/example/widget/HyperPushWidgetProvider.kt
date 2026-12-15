package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.core.ShizukuShellExecutor
import com.example.data.HyperPushPreferences
import com.example.service.HeartbeatReceiver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * [DEMO 7] 4x1 Ceramic / Obsidian Home-Screen Widget.
 * Displays live engine status dot, "HyperPush" title, "5228 • <ms>ms • <N> apps" subtitle,
 * and a 1-tap sculpted "Heal" pill button that runs a background FCM 5228 probe + Shizuku
 * bucket-drift heal pass and immediately refreshes the widget.
 */
class HyperPushWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateSingleWidget(context, appWidgetManager, appWidgetId, isHealing = false)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_WIDGET_HEAL) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val component = ComponentName(appContext, HyperPushWidgetProvider::class.java)
            val widgetIds = manager.getAppWidgetIds(component)

            // Immediately show "Healing..." feedback on the pill
            for (id in widgetIds) {
                updateSingleWidget(appContext, manager, id, isHealing = true)
            }

            val pendingResult = goAsync()
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                try {
                    withTimeoutOrNull(7_000L) {
                        val prefs = HyperPushPreferences(appContext)
                        HeartbeatReceiver.probeMtglSocketNow(appContext, prefs)
                        if (prefs.isEngineActive() && ShizukuShellExecutor.isShizukuReady()) {
                            ShizukuShellExecutor.healDriftedProtectedApps(
                                context = appContext,
                                protectedKeys = prefs.getProtectedApps(),
                                preferences = prefs
                            )
                        }
                    }
                } catch (_: Throwable) {
                    // Best-effort background heal & probe
                } finally {
                    requestUpdate(appContext)
                    runCatching { pendingResult.finish() }
                }
            }
        }
    }

    companion object {
        const val ACTION_WIDGET_HEAL = "com.hyperpush.app.ACTION_WIDGET_HEAL"

        fun requestUpdate(context: Context) {
            runCatching {
                val appContext = context.applicationContext
                val manager = AppWidgetManager.getInstance(appContext)
                val component = ComponentName(appContext, HyperPushWidgetProvider::class.java)
                val ids = manager.getAppWidgetIds(component)
                if (ids.isNotEmpty()) {
                    for (id in ids) {
                        updateSingleWidget(appContext, manager, id, isHealing = false)
                    }
                }
                HyperPushCompactWidgetProvider.requestUpdate(appContext)
            }
        }

        private fun updateSingleWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
            isHealing: Boolean
        ) {
            val prefs = HyperPushPreferences(context)
            val isEngineActive = prefs.isEngineActive()
            val isAutoPaused = prefs.isSleepingNow() ||
                prefs.isLowBatteryPaused() ||
                prefs.isThermalPaused() ||
                prefs.isDndPaused()
            val isPaused = !isEngineActive || isAutoPaused
            val protectedCount = prefs.getProtectedApps().size
            val lastLatency = prefs.getLastLatencyMs()
            val isReachable = prefs.isLastSocketReachable()

            val latencyLabel = when {
                isPaused -> context.getString(R.string.quality_paused)
                isReachable && lastLatency >= 0L -> "${lastLatency}ms"
                else -> "Ready"
            }
            val subtitleText = "5228 • $latencyLabel • $protectedCount apps"

            val views = RemoteViews(context.packageName, R.layout.widget_hyperpush_4x1)
            views.setImageViewResource(
                R.id.widget_status_dot,
                if (!isPaused) R.drawable.widget_dot_active else R.drawable.widget_dot_idle
            )
            views.setTextViewText(R.id.widget_title, context.getString(R.string.app_name))
            views.setTextViewText(R.id.widget_subtitle, subtitleText)
            views.setTextViewText(
                R.id.widget_btn_heal,
                if (isHealing) context.getString(R.string.widget_btn_healing)
                else context.getString(R.string.widget_btn_heal)
            )

            // Tap left info area -> open MainActivity
            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openAppPendingIntent = PendingIntent.getActivity(
                context,
                appWidgetId,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_info_area, openAppPendingIntent)

            // Tap right "Heal" pill -> trigger ACTION_WIDGET_HEAL broadcast
            val healIntent = Intent(context, HyperPushWidgetProvider::class.java).apply {
                action = ACTION_WIDGET_HEAL
            }
            val healPendingIntent = PendingIntent.getBroadcast(
                context,
                appWidgetId + 10_000,
                healIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_btn_heal, healPendingIntent)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
