package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.UserManager
import com.example.core.PushMode
import com.example.data.HyperPushPreferences

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_LOCKED_BOOT_COMPLETED) {
            return
        }

        val appContext = context.applicationContext
        val userManager = appContext.getSystemService(UserManager::class.java)
        if (userManager != null && !userManager.isUserUnlocked) {
            // Credential-encrypted SharedPreferences are unavailable until unlock;
            // BOOT_COMPLETED will fire right after unlock.
            return
        }

        val prefs = try {
            HyperPushPreferences(appContext)
        } catch (_: Throwable) {
            return
        }

        CallWakeReapplyWorker.syncSchedule(appContext)

        if (prefs.isSleepScheduleEnabled()) {
            val inSleepWindow = HeartbeatReceiver.isWithinSleepWindow(
                startHour = prefs.getSleepStartHour(),
                endHour = prefs.getSleepEndHour()
            )
            if (!inSleepWindow && prefs.isSleepingNow()) {
                prefs.setSleepingNow(false)
            }
            SleepScheduleReceiver.scheduleNextAlarms(appContext)
        } else if (prefs.isSleepingNow()) {
            prefs.setSleepingNow(false)
        }

        if (!prefs.isEngineActive()) return

        val mode = prefs.getPushMode()
        val heartbeatEnabled = prefs.isHeartbeatPing4m()

        if (mode == PushMode.NORMAL || heartbeatEnabled) {
            HeartbeatReceiver.scheduleNextHeartbeat(appContext)
            HyperPushService.start(appContext)
        }

        if (mode == PushMode.SHIZUKU) {
            HyperPushService.postBootReminderNotification(appContext)
        }
    }
}
