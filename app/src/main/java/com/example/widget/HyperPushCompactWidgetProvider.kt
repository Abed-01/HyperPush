package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.core.PushMode
import com.example.core.ShizukuShellExecutor
import com.example.data.HyperPushPreferences
import com.example.service.HeartbeatReceiver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Compact 2x1 Ceramic Light / Obsidian Dark Home-Screen Widget.
 * Left side: status label (Solid / Flaky / Paused) above live latency (e.g. 46 ms).
 * Right side: compact 1-tap Heal pill using goAsync() without blocking the main thread.
 */
class HyperPushCompactWidgetProvider : AppWidgetProvider() {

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
        if (intent.action == ACTION_COMPACT_WIDGET_HEAL || intent.action == HyperPushWidgetProvider.ACTION_WIDGET_HEAL) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val component = ComponentName(appContext, HyperPushCompactWidgetProvider::class.java)
            val widgetIds = manager.getAppWidgetIds(component)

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
                    HyperPushWidgetProvider.requestUpdate(appContext)
                    runCatching { pendingResult.finish() }
                }
            }
        }
    }

    companion object {
        const val ACTION_COMPACT_WIDGET_HEAL = "com.hyperpush.app.ACTION_COMPACT_WIDGET_HEAL"

        fun requestUpdate(context: Context) {
            runCatching {
                val appContext = context.applicationContext
                val manager = AppWidgetManager.getInstance(appContext)
                val component = ComponentName(appContext, HyperPushCompactWidgetProvider::class.java)
                val ids = manager.getAppWidgetIds(component)
                if (ids.isNotEmpty()) {
                    for (id in ids) {
                        updateSingleWidget(appContext, manager, id, isHealing = false)
                    }
                }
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
            val isSleeping = prefs.isSleepingNow()
            val isLowBatteryPaused = prefs.isLowBatteryPaused()
            val isThermalPaused = prefs.isThermalPaused()
            val isDndPaused = prefs.isDndPaused()
            val pushMode = prefs.getPushMode()
            val heartbeatOn = prefs.isHeartbeatPing4m()
            val lastLatency = prefs.getLastLatencyMs()
            val isReachable = prefs.isLastSocketReachable()

            val isPaused = !isEngineActive ||
                isSleeping ||
                isLowBatteryPaused ||
                isThermalPaused ||
                isDndPaused ||
                (!heartbeatOn && pushMode != PushMode.NORMAL)
            val isFlaky = !isPaused && (!isReachable || lastLatency > 250L)

            val (statusText, statusColorRes) = when {
                isPaused -> context.getString(R.string.quality_paused) to R.color.widget_compact_status_paused
                isFlaky -> context.getString(R.string.quality_flaky) to R.color.widget_compact_status_flaky
                else -> context.getString(R.string.quality_solid) to R.color.widget_compact_status_solid
            }

            val latencyText = when {
                isReachable && lastLatency >= 0L -> "$lastLatency ms"
                isPaused -> context.getString(R.string.widget_compact_latency_placeholder)
                else -> context.getString(R.string.uptime_status_error)
            }

            val views = RemoteViews(context.packageName, R.layout.widget_hyperpush_compact)
            views.setTextViewText(R.id.widget_compact_status, statusText)
            views.setTextColor(
                R.id.widget_compact_status,
                ContextCompat.getColor(context, statusColorRes)
            )
            views.setTextViewText(R.id.widget_compact_latency, latencyText)
            views.setTextViewText(
                R.id.widget_compact_btn_heal,
                if (isHealing) context.getString(R.string.widget_btn_healing)
                else context.getString(R.string.widget_btn_heal)
            )

            // Tap left status area -> open MainActivity
            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openAppPendingIntent = PendingIntent.getActivity(
                context,
                appWidgetId + 20_000,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_compact_info_area, openAppPendingIntent)

            // Tap right "Heal" pill -> trigger compact widget heal broadcast
            val healIntent = Intent(context, HyperPushCompactWidgetProvider::class.java).apply {
                action = ACTION_COMPACT_WIDGET_HEAL
            }
            val healPendingIntent = PendingIntent.getBroadcast(
                context,
                appWidgetId + 30_000,
                healIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_compact_btn_heal, healPendingIntent)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
