/*
 * ARMORY Project Original (2026)
 * armory31 (github.com/armory31)
 * Licensed Under GPL-3.0 | see git history for contributors
 */

package com.ruben.spotitube.utils

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.ruben.spotitube.BuildConfig
import timber.log.Timber

class UpdateCheckWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        Timber.d("UpdateCheck: doWork started, runAttemptCount=$runAttemptCount")
        val getVersionResult = Updater.getLatestVersionName(forceRefresh = true)
        val latest = getVersionResult.getOrElse { err ->
            Timber.d("UpdateCheck: getLatestVersionName failed: ${err.message}")
            return if (runAttemptCount < 3) Result.retry() else Result.success()
        }
        Timber.d("UpdateCheck: getLatestVersionName succeeded, version=$latest")
        val isNewer = Updater.isNewerVersion(latest, BuildConfig.VERSION_NAME)
        Timber.d("UpdateCheck: isNewerVersion result=$isNewer (latest=$latest, current=${BuildConfig.VERSION_NAME})")
        if (isNewer) {
            UpdateNotificationManager.notifyIfNewVersion(applicationContext, latest)
        }
        return Result.success()
    }
}
