/*
 * ARMORY Project Original (2026)
 * armory31 (github.com/armory31)
 * Licensed Under GPL-3.0 | see git history for contributors
 */

package com.ruben.spotitube.utils

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.datastore.preferences.core.edit
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.ruben.spotitube.BuildConfig
import com.ruben.spotitube.MainActivity
import com.ruben.spotitube.R
import com.ruben.spotitube.constants.LastNotifiedVersionKey
import com.ruben.spotitube.constants.LastPushedVersionKey
import java.util.concurrent.TimeUnit
import androidx.core.net.toUri
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.first
import timber.log.Timber

object UpdateNotificationManager {
    private const val CHANNEL_ID = "update_notification_channel"
    private const val NOTIFICATION_ID = 9999
    private const val WORK_NAME = "update_check_work_v2"

    @Volatile
    var isAppVisible = false

    private fun createNotificationChannel(context: Context) {
        val name = context.getString(R.string.update_notification_channel_name)
        val descriptionText = context.getString(R.string.update_notification_channel_desc)
        val channel = NotificationChannelCompat.Builder(CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_DEFAULT)
            .setName(name)
            .setDescription(descriptionText)
            .build()
        NotificationManagerCompat.from(context).createNotificationChannel(channel)
    }

    fun schedulePeriodicUpdateCheck(context: Context) {
        Timber.d("UpdateCheck: schedulePeriodicUpdateCheck called")
        WorkManager.getInstance(context).cancelUniqueWork("update_check_work")

        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .setRequiresBatteryNotLow(true)
            .build()

        val updateCheckRequest = PeriodicWorkRequestBuilder<UpdateCheckWorker>(
            6, TimeUnit.HOURS,
            30, TimeUnit.MINUTES
        )
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE,
            updateCheckRequest
        )
    }

    fun checkOnLaunch(context: Context) {
        Timber.d("UpdateCheck: checkOnLaunch called")
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = OneTimeWorkRequestBuilder<UpdateCheckWorker>()
            .setConstraints(constraints)
            .setInitialDelay(15, TimeUnit.SECONDS)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            "update_check_on_launch",
            ExistingWorkPolicy.KEEP,
            request
        )
    }

    suspend fun notifyIfNewVersion(context: Context, latestVersion: String) {
        try {
            val isNewer = Updater.isNewerVersion(latestVersion, BuildConfig.VERSION_NAME)
            if (isNewer) {
                context.dataStore.edit { preferences ->
                    preferences[LastNotifiedVersionKey] = latestVersion
                }
            }

            val areNotificationsEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
            var pushed = false

            if (!isAppVisible && areNotificationsEnabled && isNewer) {
                context.dataStore.edit { preferences ->
                    val lastPushed = preferences[LastPushedVersionKey] ?: ""
                    if (lastPushed != latestVersion) {
                        preferences[LastPushedVersionKey] = latestVersion
                        pushed = true
                    }
                }
                if (pushed) {
                    showUpdateNotification(context, latestVersion)
                }
            }

            val prefs = context.dataStore.data.first()
            val currentNotified = prefs[LastNotifiedVersionKey] ?: ""
            val currentPushed = prefs[LastPushedVersionKey] ?: ""
            Timber.d("UpdateCheck: notifyIfNewVersion latestVersion=$latestVersion, LastNotifiedVersionKey=$currentNotified, LastPushedVersionKey=$currentPushed, isAppVisible=$isAppVisible, areNotificationsEnabled=$areNotificationsEnabled, published=$pushed")
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Timber.e(e, "UpdateCheck: error in notifyIfNewVersion")
        }
    }

    private suspend fun showUpdateNotification(context: Context, newVersion: String) {
        createNotificationChannel(context)

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("navigate_to", "settings/update")
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            context,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val downloadIntent = Intent(Intent.ACTION_VIEW, Updater.getLatestDownloadUrl().toUri()).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        val downloadPendingIntent = PendingIntent.getActivity(
            context,
            1,
            downloadIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.small_icon)
            .setContentTitle(context.getString(R.string.update_notification_title))
            .setContentText(context.getString(R.string.update_notification_text, newVersion))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(openAppPendingIntent)
            .setAutoCancel(true)
            .addAction(
                R.drawable.download,
                context.getString(R.string.download),
                downloadPendingIntent
            )
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // Missing POST_NOTIFICATIONS permission
        }
    }

    fun cancelUpdateNotification(context: Context) {
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
    }
}
