package com.example.service

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.R
import com.example.core.UpdateChecker
import com.example.data.HyperPushPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

/**
 * Battery-friendly, zero-spam periodic background worker that checks GitHub Releases
 * once every 24 hours when connected and posts strictly 1 notification per new release version.
 * Tapping the notification opens the GitHub Release page directly in the browser.
 */
class UpdateCheckWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            val release = UpdateChecker.checkForUpdate() ?: return@withContext Result.success()
            val latestVersion = release.versionName.trim()
            if (latestVersion.isBlank()) return@withContext Result.success()

            val prefs = HyperPushPreferences(applicationContext)
            if (latestVersion == prefs.getSkippedUpdateVersion() ||
                latestVersion == prefs.getLastNotifiedUpdateTag()
            ) {
                return@withContext Result.success()
            }

            prefs.setLastNotifiedUpdateTag(latestVersion)
            postUpdateNotification(latestVersion, release.htmlUrl)
        } catch (_: Throwable) {
            // Silent fail to stay battery-friendly and avoid retry storms
        }
        Result.success()
    }

    private fun postUpdateNotification(
        latestVersion: String,
        releaseHtmlUrl: String = FALLBACK_RELEASE_URL
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        ensureNotificationChannel(applicationContext)

        val targetUrl = releaseHtmlUrl.ifBlank { FALLBACK_RELEASE_URL }
        val openBrowserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        val contentPendingIntent = PendingIntent.getActivity(
            applicationContext,
            NOTIFICATION_REQUEST_CODE,
            openBrowserIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_tile_hyperpush)
            .setContentTitle(
                applicationContext.getString(R.string.notif_update_title_fmt, latestVersion)
            )
            .setContentText(applicationContext.getString(R.string.notif_update_text))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(applicationContext).notify(NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // Ignore if notification permission was revoked
        } catch (_: Throwable) {
            // Ignore platform notification posting errors
        }
    }

    private fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val existing = manager.getNotificationChannel(CHANNEL_ID)
        if (existing != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notif_channel_updates_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.notif_channel_updates_desc)
        }
        manager.createNotificationChannel(channel)
    }

    companion object {
        const val UNIQUE_WORK_NAME = "hyperpush_update_check"
        const val CHANNEL_ID = "hyperpush_updates"
        const val EXTRA_OPEN_UPDATE_DIALOG = "open_update_dialog"
        private const val FALLBACK_RELEASE_URL = "https://github.com/Abed-01/HyperPush/releases/latest"
        private const val NOTIFICATION_ID = 5230
        private const val NOTIFICATION_REQUEST_CODE = 5230

        fun schedulePeriodicCheck(context: Context) {
            runCatching {
                val constraints = Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
                val workRequest = PeriodicWorkRequestBuilder<UpdateCheckWorker>(
                    24,
                    TimeUnit.HOURS
                )
                    .setConstraints(constraints)
                    .build()
                WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                    UNIQUE_WORK_NAME,
                    ExistingPeriodicWorkPolicy.UPDATE,
                    workRequest
                )
            }
        }
    }
}
