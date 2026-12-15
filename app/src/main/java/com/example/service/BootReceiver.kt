package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.UserManager

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_LOCKED_BOOT_COMPLETED &&
            action != Intent.ACTION_USER_UNLOCKED
        ) {
            return
        }

        val appContext = context.applicationContext
        val userManager = appContext.getSystemService(UserManager::class.java)
        if (userManager != null && !userManager.isUserUnlocked) {
            // Credential-encrypted storage & Shizuku binder are unavailable until user unlock;
            // ACTION_USER_UNLOCKED / BOOT_COMPLETED will fire right after unlock.
            return
        }

        // Anti-Boot-Storm Settle Delay: defer post-boot Shizuku heal & service settle by 10s
        // via WorkManager so boot-time CPU and Shizuku binder startup contention settle cleanly.
        BootSettleWorker.enqueuePostBootSettle(appContext)
    }
}
